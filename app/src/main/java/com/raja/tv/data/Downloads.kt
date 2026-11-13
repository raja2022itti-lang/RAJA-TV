package com.raja.tv.data

import android.content.Context
import android.net.ConnectivityManager
import android.os.StatFs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Films and episodes kept on the device to watch without internet. One file at a time, in the order asked
 * (a whole season goes into the queue episode by episode). The list is kept (sealed, as the links carry the
 * subscription) and comes back after the app or the device is restarted; a download cut by the network goes on
 * from where it stopped. Live channels are never downloaded. Nothing protected is worked around: a link the
 * server does not give as a plain file is refused with the reason.
 */
object Downloads {
    enum class State { QUEUED, RUNNING, PAUSED, WAITING, DONE, FAILED }

    /** Why a download stopped; shown to the viewer in their language. */
    enum class Why { NONE, STREAM_ONLY, NOT_A_FILE, REFUSED, NOT_FOUND, NO_SPACE, NETWORK, STORAGE }

    data class Item(
        /** "movie:<id>" or "ep:<id>": the same keys as «كمّل المشاهدة». */
        val key: String,
        val title: String,
        val poster: String?,
        val url: String,
        val showId: String? = null,
        val showName: String? = null,
        val season: Int = 0,
        val episode: Int = 0,
        val state: State = State.QUEUED,
        val done: Long = 0,
        /** Bytes in all; 0 when the server does not say. */
        val total: Long = 0,
        val why: Why = Why.NONE,
        val file: String = "",
        val added: Long = System.currentTimeMillis(),
    ) {
        val isEpisode get() = showId != null
        val progress get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
    }

    val items = MutableStateFlow<List<Item>>(emptyList())
    /** Free bytes where the downloads are kept. */
    val free = MutableStateFlow(0L)

    private const val FILE = "downloads.json"
    /** Kept free on the device after a download, so the system and other apps are not starved. */
    const val MARGIN = 300L * 1024 * 1024

    private lateinit var dir: File
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var worker: Job? = null
    private var started = false
    private lateinit var http: OkHttpClient

    fun init(context: Context, client: OkHttpClient) {
        if (started) return
        started = true
        dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "downloads").apply { mkdirs() }
        // No overall time limit (films are big); a stall of 30 s counts as a cut connection.
        http = client.newBuilder().callTimeout(0, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
        items.value = load().map { if (it.state == State.RUNNING || it.state == State.WAITING) it.copy(state = State.QUEUED) else it }
        updateFree()
        kick()
        // When the network comes back, waiting downloads go on at once.
        runCatching {
            context.getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    change { list -> list.map { if (it.state == State.WAITING) it.copy(state = State.QUEUED) else it } }
                    kick()
                }
            })
        }
    }

    // --------------------------------------------------------------- asking

    /** Puts [list] in the queue (already there: left as it is, a failed one is tried again). */
    fun add(list: List<Item>) {
        change { now ->
            val have = now.associateBy { it.key }
            val again = list.filter { have[it.key]?.state == State.FAILED }.map { it.key }.toSet()
            now.map { if (it.key in again) it.copy(state = State.QUEUED, why = Why.NONE) else it } +
                list.filter { it.key !in have }.map { it.copy(state = State.QUEUED, file = fileFor(it.key)) }
        }
        kick()
    }

    fun pause(key: String) {
        change { l -> l.map { if (it.key == key && it.state != State.DONE) it.copy(state = State.PAUSED) else it } }
        restartWorker()
    }

    fun resume(key: String) {
        change { l -> l.map { if (it.key == key && it.state != State.DONE) it.copy(state = State.QUEUED, why = Why.NONE) else it } }
        kick()
    }

    /** Cancels (or deletes when finished): the item and its file are gone. */
    fun remove(key: String) {
        val it = items.value.firstOrNull { i -> i.key == key } ?: return
        change { l -> l.filterNot { i -> i.key == key } }
        restartWorker()
        File(it.file).delete()
        updateFree()
    }

    /** Cancels everything of a series' season still downloading (the finished ones stay). */
    fun cancelSeason(showId: String, season: Int) {
        items.value.filter { it.showId == showId && it.season == season && it.state != State.DONE }.forEach { remove(it.key) }
    }

    fun of(key: String) = items.value.firstOrNull { it.key == key }

    /** The file to play without internet, when this one is fully downloaded. */
    fun localFile(key: String): File? = of(key)?.takeIf { it.state == State.DONE }?.let { File(it.file) }?.takeIf { it.exists() && it.length() > 0 }

    // --------------------------------------------------------------- the worker

    private fun kick() {
        if (worker?.isActive == true) return
        worker = scope.launch { run() }
    }

    private fun restartWorker() {
        worker?.cancel()
        worker = null
        kick()
    }

    private suspend fun run() {
        while (coroutineContext.isActive) {
            val next = items.value.firstOrNull { it.state == State.QUEUED } ?: return
            set(next.key) { it.copy(state = State.RUNNING, why = Why.NONE) }
            val result = try {
                fetch(http, next.url, File(next.file), free = { freeBytes() }) { done, total ->
                    set(next.key) { it.copy(done = done, total = if (total > 0) total else it.total) }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            }
            when (result) {
                Why.NONE -> set(next.key) { it.copy(state = State.DONE, done = File(it.file).length(), total = File(it.file).length()) }
                Why.NETWORK -> {
                    // The connection was cut: waits, then goes on from where it stopped.
                    set(next.key) { it.copy(state = State.WAITING, why = Why.NETWORK) }
                    delay(20_000)
                    set(next.key) { if (it.state == State.WAITING) it.copy(state = State.QUEUED) else it }
                }
                else -> set(next.key) { it.copy(state = State.FAILED, why = result) }
            }
            updateFree()
        }
    }

    /**
     * Downloads [url] into [file], going on from the bytes already there. Returns [Why.NONE] when complete, or
     * why not. Kept apart from the queue to be tested on its own.
     */
    suspend fun fetch(
        http: OkHttpClient, url: String, file: File, free: () -> Long, progress: (Long, Long) -> Unit,
    ): Why {
        // A stream cut into pieces (HLS) or a live link is not a file to keep.
        if (Regex("\\.m3u8?(\\?|$)|/live/", RegexOption.IGNORE_CASE).containsMatchIn(url)) return Why.STREAM_ONLY
        val have = if (file.exists()) file.length() else 0L
        val req = Request.Builder().url(url).header("User-Agent", Repo.USER_AGENT)
            .apply { if (have > 0) header("Range", "bytes=$have-") }.build()
        return try {
            http.newCall(req).execute().use { r ->
                when {
                    r.code == 416 && have > 0 -> return Why.NONE // already whole
                    r.code == 401 || r.code == 403 -> return Why.REFUSED
                    r.code == 404 || r.code == 410 -> return Why.NOT_FOUND
                    !r.isSuccessful -> return Why.NETWORK
                }
                val type = r.header("Content-Type").orEmpty().lowercase()
                if (type.startsWith("text/") || type.contains("mpegurl") || type.contains("json")) return Why.NOT_A_FILE
                val resumed = r.code == 206
                val body = r.body ?: return Why.NETWORK
                val length = body.contentLength()
                val total = if (length > 0) (if (resumed) have + length else length) else 0L
                // Enough room for the rest, and some left over.
                if (length > 0 && free() - length < MARGIN) return Why.NO_SPACE
                file.parentFile?.mkdirs()
                RandomAccessFile(file, "rw").use { out ->
                    var done = if (resumed) have else 0L
                    if (!resumed) out.setLength(0)
                    out.seek(done)
                    val buf = ByteArray(64 * 1024)
                    var last = 0L
                    body.byteStream().use { input ->
                        while (true) {
                            if (!coroutineContext.isActive) return Why.NETWORK
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            if (done - last > 512 * 1024) {
                                last = done
                                progress(done, total)
                                if (length <= 0 && free() < MARGIN) return Why.NO_SPACE
                            }
                        }
                    }
                    progress(done, total)
                    if (total > 0 && done < total) return Why.NETWORK
                }
                Why.NONE
            }
        } catch (e: IOException) {
            if (e.message?.contains("ENOSPC", true) == true || e.message?.contains("No space", true) == true) Why.NO_SPACE else Why.NETWORK
        }
    }

    // --------------------------------------------------------------- storage

    fun freeBytes(): Long = runCatching { StatFs(dir.path).availableBytes }.getOrDefault(0L)

    private fun updateFree() {
        free.value = freeBytes()
    }

    private fun fileFor(key: String) = File(dir, key.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".video").path

    private val lock = Any()

    private fun change(f: (List<Item>) -> List<Item>) {
        synchronized(lock) {
            items.value = f(items.value)
            save(items.value)
        }
    }

    private fun set(key: String, f: (Item) -> Item) = change { l -> l.map { if (it.key == key) f(it) else it } }

    private fun save(list: List<Item>) {
        Repo.writePrivate(FILE, toJson(list))
    }

    private fun load(): List<Item> = runCatching { fromJson(Repo.readPrivate(FILE) ?: return emptyList()) }.getOrDefault(emptyList())

    fun toJson(list: List<Item>): String = JSONArray().apply {
        list.forEach { i ->
            put(JSONObject().put("k", i.key).put("t", i.title).put("p", i.poster.orEmpty()).put("u", i.url)
                .put("si", i.showId.orEmpty()).put("sn", i.showName.orEmpty()).put("s", i.season).put("e", i.episode)
                .put("st", i.state.name).put("d", i.done).put("tt", i.total).put("w", i.why.name).put("f", i.file).put("a", i.added))
        }
    }.toString()

    fun fromJson(text: String): List<Item> {
        val a = JSONArray(text)
        return (0 until a.length()).mapNotNull { n ->
            val o = a.optJSONObject(n) ?: return@mapNotNull null
            Item(
                o.optString("k"), o.optString("t"), o.optString("p").ifBlank { null }, o.optString("u"),
                o.optString("si").ifBlank { null }, o.optString("sn").ifBlank { null }, o.optInt("s"), o.optInt("e"),
                runCatching { State.valueOf(o.optString("st")) }.getOrDefault(State.QUEUED), o.optLong("d"), o.optLong("tt"),
                runCatching { Why.valueOf(o.optString("w")) }.getOrDefault(Why.NONE), o.optString("f"), o.optLong("a")
            )
        }
    }

    /** «تحميلاتي» in order: films (newest first), then each series by name, season and episode. */
    fun ordered(list: List<Item>): List<Item> {
        val films = list.filter { !it.isEpisode }.sortedByDescending { it.added }
        val eps = list.filter { it.isEpisode }.sortedWith(compareBy({ it.showName.orEmpty().lowercase() }, { it.season }, { it.episode }))
        return films + eps
    }
}
