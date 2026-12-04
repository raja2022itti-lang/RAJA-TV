package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.raja.tv.R
import com.raja.tv.data.Account
import com.raja.tv.data.Panel
import com.raja.tv.data.PanelDenied
import com.raja.tv.data.PanelTemporary
import com.raja.tv.data.Repo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The panel's refusal, in the viewer's language. */
fun panelMessage(code: String, fallback: String?): String = when (code) {
    "wrong" -> S.ErrWrong.t
    "disabled" -> S.ErrDisabled.t
    "expired" -> S.ErrExpired.t
    "too_many" -> S.ErrTooMany.t
    else -> fallback ?: S.ErrWrong.t
}

/**
 * Signs in a user: through the panel for RAJA accounts (it gives the current server); an older user
 * kept on this TV with its own server signs in as before. Throws [PanelDenied] and others.
 */
suspend fun signInWith(a: Account) {
    val account = if (a.panel || a.kind != Account.M3U && a.server.isBlank()) Panel.login(a.user, a.pass) else a
    Repo.verify(account)
    Repo.signIn(account)
}

/** The reason a sign-in failed, in the viewer's language. */
fun signInError(e: Exception): String = when (e) {
    is PanelDenied -> panelMessage(e.code, com.raja.tv.data.Redact.of(e))
    is PanelTemporary -> panelMessage(e.code, com.raja.tv.data.Redact.of(e))
    else -> S.ErrSignIn.f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
}

/**
 * Signing in with the RAJA account: username and password only (the panel knows the server).
 * [adding]: a further user, opened from the settings (the users already kept stay).
 */
@Composable
fun LoginScreen(adding: Boolean = false, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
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
        if (user.isBlank() || pass.isBlank()) {
            error = S.NeedUserPass.t
            return
        }
        busy = true
        error = null
        scope.launch {
            try {
                signInWith(Account(Account.XTREAM, user = user.trim(), pass = pass.trim(), panel = true))
                onDone()
            } catch (e: Exception) {
                error = signInError(e)
            } finally {
                busy = false
            }
        }
    }

    Row(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(K.Accent.copy(alpha = 0.10f), Color.Transparent), radius = 1200f))
    ) {
        // The form (on the right in Arabic, on the left in English).
        Column(
            Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 48.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            if (!adding) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Btn(S.OtherLanguage.t) { Lang.set(if (Lang.en) "ar" else "en") }
                }
            } else {
                Text(S.AddUserTitle.t, style = txt(22, true, K.Accent))
            }
            Text(S.LoginHint.t, style = txt(16, color = K.Text2))
            // A saved account could not be opened safely (lost key or damaged data): nothing of it is shown.
            if (Repo.store.signInAgain) Text(S.SignInAgain.t, style = txt(15, true, K.Accent))
            val fm = androidx.compose.ui.platform.LocalFocusManager.current
            Field(S.Username.t, user, KeyboardType.Text, modifier = Modifier.focusRequester(first).remoteArrows(fm),
                ime = androidx.compose.ui.text.input.ImeAction.Next,
                onIme = { fm.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }) { user = it }
            PasswordField(pass, showPass, { pass = it }, Modifier.remoteArrows(fm), onIme = { fm.clearFocus(); submit() }) { showPass = !showPass }
            ShowPasswordBox(showPass) { showPass = !showPass }
            Text(
                if (busy) S.SigningIn.t else S.SignIn.t,
                style = txt(22, true, K.OnAccent),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .tvClick(RoundedCornerShape(16.dp), onClick = { submit() })
                    .background(K.Accent)
                    .padding(vertical = 14.dp)
            )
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
        }
        AccentDivider(Modifier.padding(vertical = 40.dp))
        // The falcon.
        Box(
            Modifier
                .weight(0.9f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            BrandLogo(Modifier.widthIn(max = 320.dp).fillMaxWidth(0.8f))
        }
    }
}

@Composable
private fun PasswordField(value: String, visible: Boolean, onChange: (String) -> Unit, modifier: Modifier = Modifier, onIme: () -> Unit = {}, onToggle: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(S.Password.t) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onIme() }),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            // The eye: shows or hides the password (the check box below does the same).
            Box(
                Modifier
                    .tvClick(RoundedCornerShape(10.dp), lift = false, onClick = onToggle)
                    .padding(8.dp)
            ) {
                AppIcon(if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye, K.Accent, 22.dp)
            }
        },
        colors = fieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun ShowPasswordBox(on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .tvClick(RoundedCornerShape(10.dp), lift = false, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(2.dp, K.Accent, RoundedCornerShape(6.dp))
                .background(if (on) K.Accent else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            if (on) Text("✓", style = txt(15, true, K.OnAccent))
        }
        Spacer(Modifier.width(10.dp))
        Text(S.ShowPassword.t, style = txt(16))
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    type: KeyboardType,
    modifier: Modifier = Modifier,
    ime: androidx.compose.ui.text.input.ImeAction = androidx.compose.ui.text.input.ImeAction.Default,
    onIme: () -> Unit = {},
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ime),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onNext = { onIme() }, onDone = { onIme() }),
        colors = fieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}

/** On a TV remote, up/down leave a text field (the field would otherwise keep the arrows). */
private fun Modifier.remoteArrows(fm: androidx.compose.ui.focus.FocusManager): Modifier = this.onPreviewKeyEvent { e ->
    if (e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (e.key) {
        androidx.compose.ui.input.key.Key.DirectionDown -> fm.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
        androidx.compose.ui.input.key.Key.DirectionUp -> fm.moveFocus(androidx.compose.ui.focus.FocusDirection.Up)
        else -> false
    }
}
