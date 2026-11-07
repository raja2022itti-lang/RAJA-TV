package com.raja.tv.data

import com.raja.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

/** The panel refused the customer (wrong details, stopped, expired): the message is for the viewer. */
class PanelDenied(message: String, val code: String) : IOException(message)

/**
 * RAJA Panel: the customer signs in with only a username and password, and the panel answers with
 * the server their line is on. Asked again on every start, so a customer moved to another server
 * (or stopped) follows the panel.
 */
object Panel {
    val url: String get() = BuildConfig.PANEL_URL.trimEnd('/')

    /** The customer's Xtream account from the panel; throws [PanelDenied] or a network error. */
    suspend fun login(user: String, pass: String): Account = withContext(Dispatchers.IO) {
        val body = JSONObject().put("username", user.trim()).put("password", pass.trim())
            .put("app", "RAJA TV ${BuildConfig.VERSION_NAME}")
            .toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url("$url/api/login").post(body).build()
        Repo.http.newCall(req).execute().use { r ->
            val text = r.body?.string().orEmpty()
            val o = try {
                JSONObject(text)
            } catch (e: Exception) {
                throw IOException("اللوحة ما ردّت (HTTP ${r.code})")
            }
            if (!r.isSuccessful || !o.optBoolean("ok")) {
                val msg = o.optString("message").ifBlank { "ما قدرنا ندخل (HTTP ${r.code})" }
                // 429 and server errors are temporary: only a clear refusal signs the customer out.
                if (r.code == 401 || r.code == 403) throw PanelDenied(msg, o.optString("error"))
                throw IOException(msg)
            }
            Account(
                kind = Account.XTREAM,
                server = o.getString("server").trimEnd('/'),
                user = o.getString("username"),
                pass = o.getString("password"),
                panel = true
            )
        }
    }
}
