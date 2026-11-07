package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Account
import com.raja.tv.data.Panel
import com.raja.tv.data.PanelDenied
import com.raja.tv.data.Repo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Adding the subscription. First choice: RAJA account (username and password only; the panel knows the
 * server). Also: Xtream Codes (server, user, password) or an M3U link.
 */
@Composable
fun LoginScreen(onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    // "panel", "xtream" or "m3u"
    var mode by remember { mutableStateOf("panel") }
    var server by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var m3u by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { first.requestFocus() }
        }
    }

    fun submit() {
        if (busy) return
        if (mode == "panel") {
            if (user.isBlank() || pass.isBlank()) {
                error = "اكتب اسم المستخدم وكلمة المرور."
                return
            }
            busy = true
            error = null
            scope.launch {
                try {
                    val account = Panel.login(user, pass)
                    Repo.verify(account)
                    Repo.signIn(account)
                    onDone()
                } catch (e: PanelDenied) {
                    error = e.message
                } catch (e: Exception) {
                    error = "ما قدرنا ندخل: تأكد من اتصال التلفزيون بالنت. (${e.message ?: "خطأ"})"
                } finally {
                    busy = false
                }
            }
            return
        }
        val account = if (mode == "xtream") {
            if (server.isBlank()) {
                error = "اكتب رابط الخادم."
                return
            }
            Account.xtream(server, user, pass).also {
                if (it.user.isBlank() || it.pass.isBlank()) {
                    error = "اكتب اسم المستخدم وكلمة المرور."
                    return
                }
            }
        } else {
            val link = m3u.trim()
            if (!link.startsWith("http")) {
                error = "اكتب رابط M3U كامل يبدأ بـ http."
                return
            }
            Account(Account.M3U, m3uUrl = link)
        }
        busy = true
        error = null
        scope.launch {
            try {
                Repo.verify(account)
                Repo.signIn(account)
                onDone()
            } catch (e: Exception) {
                error = "ما قدرنا ندخل: تأكد من البيانات ومن اتصال التلفزيون بالنت. (${e.message ?: "خطأ"})"
            } finally {
                busy = false
            }
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("RAJA TV", style = txt(40, true, K.Accent))
            Text(
                if (mode == "panel") "ادخل باسم المستخدم وكلمة المرور اللي وصلتك من المزوّد."
                else "أضف اشتراكك عشان تبدأ. التطبيق مشغّل فقط، وما يوفّر أي قنوات.",
                style = txt(16, color = K.Text2)
            )
            if (mode == "panel") {
                Field("اسم المستخدم", user, KeyboardType.Text, modifier = Modifier.focusRequester(first)) { user = it }
                Field("كلمة المرور", pass, KeyboardType.Password, secret = true) { pass = it }
            } else if (mode == "xtream") {
                Field("رابط الخادم (مثال: http://server.com:8080)", server, KeyboardType.Uri) { server = it }
                Field("اسم المستخدم", user, KeyboardType.Text) { user = it }
                Field("كلمة المرور", pass, KeyboardType.Password, secret = true) { pass = it }
                Text("تقدر تلصق رابط get.php كامل في خانة الخادم، وياخذ منه الاسم وكلمة المرور.", style = txt(13, color = K.Text3))
            } else {
                Field("رابط قائمة M3U", m3u, KeyboardType.Uri) { m3u = it }
            }
            error?.let {
                Text(
                    it,
                    style = txt(15, true),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(K.Live.copy(alpha = 0.25f))
                        .padding(12.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Btn(if (busy) "جارٍ الدخول…" else "دخول", primary = true) { submit() }
                Spacer(Modifier.width(14.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text("طرق دخول أخرى", style = txt(13, color = K.Text3))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("حساب RAJA", primary = mode == "panel") { mode = "panel"; error = null }
                Btn("Xtream Codes", primary = mode == "xtream") { mode = "xtream"; error = null }
                Btn("رابط M3U", primary = mode == "m3u") { mode = "m3u"; error = null }
            }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    type: KeyboardType,
    secret: Boolean = false,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = K.Text,
            unfocusedTextColor = K.Text,
            focusedBorderColor = K.Accent,
            unfocusedBorderColor = K.Surface2,
            focusedLabelColor = K.Accent,
            unfocusedLabelColor = K.Text2,
            cursorColor = K.Accent
        ),
        modifier = modifier.fillMaxWidth()
    )
}
