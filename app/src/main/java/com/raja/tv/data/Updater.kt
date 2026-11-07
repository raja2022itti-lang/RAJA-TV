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
    class Version(val code: Int, val name: String, val url: String, val notesAr: List<String> = emptyList(), val notesEn: List<String> = emptyList())

    /** A newer version than this one, once found. */
    val available = MutableStateFlow<Version?>(null)

    /** Download progress 0..100 while downloading, else null. */
    val progress = MutableStateFlow<Int?>(null)

    @Volatile
    private var checked = false

    /** Asks once per run (again when [force]); a newer version lands in [available]. */
    suspend fun check(force: Boolean = false): Version? = withContext(Dispatchers.IO) {
        if (checked && !force) return@withContext available.value
        checked = true
        val req = Request.Builder().url("${Panel.url}/api/version").build()
        Repo.http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val o = JSONObject(r.body?.string().orEmpty())
            val notes = o.optJSONObject("notes")
            fun list(key: String) = notes?.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }.orEmpty()
            val v = Version(
                o.getInt("code"), o.optString("name"), o.optString("url").ifBlank { "${Panel.url}/app.apk" },
                list("ar"), list("en")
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

    private suspend fun download(context: Context, v: Version): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "RAJA-TV.apk")
        val tmp = File(dir, "RAJA-TV.part")
        progress.value = 0
        try {
            Repo.http.newCall(Request.Builder().url(v.url).build()).execute().use { r ->
                if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                val body = r.body ?: throw IOException("Empty")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    tmp.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            if (total > 0) progress.value = (done * 100 / total).toInt()
                        }
                    }
                }
            }
            if (!tmp.renameTo(out)) {
                tmp.copyTo(out, overwrite = true)
                tmp.delete()
            }
            out
        } finally {
            progress.value = null
        }
    }
}
