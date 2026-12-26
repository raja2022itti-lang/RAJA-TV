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
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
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

/**
 * What was typed, as the server knows it: an Arabic keyboard's digits become 0-9, and spaces and
 * unseen marks (direction marks, a keyboard's stray space) go.
 */
fun typed(s: String): String = buildString {
    for (c in s) when {
        c in '٠'..'٩' -> append('0' + (c - '٠'))
        c in '۰'..'۹' -> append('0' + (c - '۰'))
        c.isWhitespace() || c.category == CharCategory.FORMAT || c.category == CharCategory.CONTROL -> {}
        else -> append(c)
    }
}

/**
 * A field used with a remote. Up and down leave it: Compose does that only for remotes it takes for a D-pad, and
 * with the others (the TV's own remote over HDMI, a phone as a remote) the selection stayed in the field for good.
 * OK on an empty field opens the keyboard (some remotes send Enter, which went on to the next field).
 */
@Composable
internal fun Modifier.remoteField(value: String): Modifier {
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    return onPreviewKeyEvent { e ->
        val move = when (e.key) {
            Key.DirectionDown -> FocusDirection.Down
            Key.DirectionUp -> FocusDirection.Up
            else -> null
        }
        when {
            Device.phone -> false
            move != null -> {
                if (e.type == KeyEventType.KeyDown) focus.moveFocus(move)
                true
            }
            value.isEmpty() && (e.key == Key.Enter || e.key == Key.NumPadEnter) -> {
                if (e.type == KeyEventType.KeyUp) keyboard?.show()
                true
            }
            else -> false
        }
    }
}

/** The reason a sign-in failed, in the viewer's language. */
fun signInError(e: Exception): String = when (e) {
    is PanelDenied -> panelMessage(e.code, com.raja.tv.data.Redact.of(e))
    is PanelTemporary -> panelMessage(e.code, com.raja.tv.data.Redact.of(e))
    is com.raja.tv.data.Unreached -> (if (e.panel) S.ErrPanelNet else S.ErrServer).f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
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
    // On a TV the letters are picked one by one with the remote: they are shown, or a slip cannot be seen.
    var showPass by remember { mutableStateOf(!Device.phone) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val first = remember { FocusRequester() }
    val language = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        settle(first)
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
                signInWith(Account(Account.XTREAM, user = typed(user), pass = typed(pass), panel = true))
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
    ) {
        // The form (on the right in Arabic, on the left in English).
        Column(
            Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 48.dp, vertical = 28.dp),
            // On a TV the fields stay in the upper half: the on-screen keyboard takes the lower one.
            verticalArrangement = if (Device.phone) Arrangement.spacedBy(14.dp, Alignment.CenterVertically) else Arrangement.spacedBy(10.dp, Alignment.Top)
        ) {
            if (!adding && Device.phone) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Btn(S.OtherLanguage.t, modifier = Modifier.focusRequester(language)) { Lang.set(if (Lang.en) "ar" else "en") }
                }
            } else if (adding) {
                Text(S.AddUserTitle.t, style = txt(22, true, K.Accent))
            }
            if (Device.phone || adding) Text(S.LoginHint.t, style = txt(16, color = K.Text2))
            else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(S.LoginHint.t, style = txt(15, color = K.Text2), modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                TvBtn(S.OtherLanguage.t, small = true, modifier = Modifier.focusRequester(language)) { Lang.set(if (Lang.en) "ar" else "en") }
            }
            // A saved account could not be opened safely (lost key or damaged data): nothing of it is shown.
            if (Repo.store.signInAgain) Text(S.SignInAgain.t, style = txt(15, true, K.Accent))
            Field(S.Username.t, user, KeyboardType.Text, modifier = Modifier.focusRequester(first).focusProperties { if (!adding) up = language }) { user = it }
            PasswordField(pass, showPass, { pass = it }, { submit() }) { showPass = !showPass }
            ShowPasswordBox(showPass) { showPass = !showPass }
            if (Device.phone) Text(
                if (busy) S.SigningIn.t else S.SignIn.t,
                style = txt(22, true, K.OnAccent),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .tvClick(RoundedCornerShape(16.dp), onClick = { submit() })
                    .background(K.Accent)
                    .padding(vertical = 14.dp)
            )
            else TvBtn(if (busy) S.SigningIn.t else S.SignIn.t, main = true, modifier = Modifier.fillMaxWidth()) { submit() }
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
private fun PasswordField(value: String, visible: Boolean, onChange: (String) -> Unit, onDone: () -> Unit, onToggle: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(S.Password.t) },
        singleLine = true,
        // The keyboard's own ✓ signs in: no hunting for the button behind it.
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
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
        modifier = Modifier.fillMaxWidth().remoteField(value)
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
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ImeAction.Next),
        colors = fieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().remoteField(value)
    )
}
