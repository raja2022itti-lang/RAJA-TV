package com.raja.tv.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.raja.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException

/**
 * The app's own update: asks RAJA Panel for the newest version, downloads it and opens the installer
 * (signed with the same key, it installs over this one and keeps everything).
 */
object Updater {
    /** [notesAr] / [notesEn]: what the update fixes, for the customer. */
    class Version(
        val code: Int, val name: String, val url: String,
        val notesAr: List<String> = emptyList(), val notesEn: List<String> = emptyList(),
        /** A second place to get the same file (RAJA Panel's own link). */
        val mirror: String = "",
    )

    /** A newer version than this one, once found. */
    val available = MutableStateFlow<Version?>(null)

    /** Download progress 0..100 while downloading, else null. */
    val progress = MutableStateFlow<Int?>(null)

    /** The panel releases the TV's and the phone's versions apart. */
    fun kind() = if (com.raja.tv.ui.Device.phone) "phone" else "tv"

    @Volatile
    private var checked = false

    /** Asks once per run (again when [force]); a newer version lands in [available]. */
    suspend fun check(force: Boolean = false): Version? = withContext(Dispatchers.IO) {
        if (BuildConfig.MINE) return@withContext null // the owner's own app is not the customers': their updates are not its
        if (checked && !force) return@withContext available.value
        checked = true
        val req = Request.Builder().url("${Panel.url}/api/version?k=${kind()}&v=${BuildConfig.VERSION_CODE}").build()
        Repo.secureHttp.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val o = JSONObject(r.body?.string().orEmpty())
            val notes = o.optJSONObject("notes")
            fun list(key: String) = notes?.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }.orEmpty()
            val v = Version(
                o.getInt("code"), o.optString("name"), o.optString("url").ifBlank { "${Panel.url}/app.apk" },
                list("ar"), list("en"),
                o.optString("mirror").ifBlank { "${Panel.url}/app.apk" }
            )
            available.value = if (v.code > BuildConfig.VERSION_CODE) v else null
            available.value
        }
    }

    enum class Result { INSTALLER_OPENED, NEEDS_PERMISSION }

    /** Downloads [v] and opens the installer (or the screen to allow installing, the first time). */
    suspend fun install(context: Context, v: Version): Result {
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            val ask = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                app.startActivity(ask)
                return Result.NEEDS_PERMISSION
            } catch (e: ActivityNotFoundException) {
                // Some TVs have no such screen: the installer itself asks.
            }
        }
        val file = download(app, v)
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        val open = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(open)
        return Result.INSTALLER_OPENED
    }

    /** For the update file: a line that stops sending for 20 s is dropped and tried again. */
    private val client by lazy {
        // The APK only over HTTPS (it installs as the app).
        Repo.secureHttp.newBuilder().readTimeout(20, java.util.concurrent.TimeUnit.SECONDS).build()
    }

    /**
     * Gets the file, trying again where it stopped (a slow or cut line does not start over),
     * and from the spare link when the first one keeps failing.
     */
    private suspend fun download(context: Context, v: Version): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "RAJA-TV.apk")
        val tmp = File(dir, "RAJA-TV-${v.code}.part")
        // Pieces of other versions are of no use.
        dir.listFiles()?.filter { it.name.endsWith(".part") && it != tmp }?.forEach { it.delete() }
        progress.value = 0
        try {
            val urls = listOf(v.url, v.mirror).filter { it.isNotBlank() }.distinct()
            var last: Exception = IOException("No link")
            for (attempt in 0 until 6) {
                val url = urls[(attempt / 2) % urls.size]
                try {
                    fetch(url, tmp)
                    if (!tmp.renameTo(out)) {
                        tmp.copyTo(out, overwrite = true)
                        tmp.delete()
                    }
                    return@withContext out
                } catch (e: IOException) {
                    last = e
                    kotlinx.coroutines.delay(1_500L * (attempt + 1))
                }
            }
            tmp.delete()
            throw last
        } finally {
            progress.value = null
        }
    }

    /** Appends to [tmp] from where it stopped; done when the whole file is there. */
    private fun fetch(url: String, tmp: File) {
        val have = if (tmp.exists()) tmp.length() else 0L
        val req = Request.Builder().url(url).apply { if (have > 0) header("Range", "bytes=$have-") }.build()
        client.newCall(req).execute().use { r ->
            if (r.code == 416) return // already complete
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val body = r.body ?: throw IOException("Empty")
            val resumed = r.code == 206
            val start = if (resumed) have else 0L
            val total = body.contentLength().let { if (it > 0) it + start else -1L }
            var done = start
            body.byteStream().use { input ->
                java.io.FileOutputStream(tmp, resumed).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        if (total > 0) progress.value = (done * 100 / total).toInt().coerceIn(0, 99)
                    }
                }
            }
            if (total > 0 && done < total) throw IOException("Cut at $done of $total")
        }
    }
}
