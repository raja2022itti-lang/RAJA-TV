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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.R
import com.raja.tv.data.Account
import com.raja.tv.data.Panel
import com.raja.tv.data.PanelDenied
import com.raja.tv.data.PanelTemporary
import com.raja.tv.data.Repo
import com.raja.tv.data.Store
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
 * Signing in with the RAJA account: username and password only (the panel knows the server).
 * Users signed in before are kept: one press signs in again; each can be deleted; new ones added.
 */
@Composable
fun LoginScreen(onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var saved by remember { mutableStateOf(Repo.store.accounts) }
    var adding by remember { mutableStateOf(saved.isEmpty()) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<Account?>(null) }
    val first = remember { FocusRequester() }
    LaunchedEffect(adding) {
        repeat(5) {
            delay(120)
            runCatching { first.requestFocus() }
        }
    }

    /** Signs in through the panel (an old non-panel user on this TV signs in as before). */
    fun signIn(a: Account) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                val account = if (a.panel || a.kind != Account.M3U && a.server.isBlank()) Panel.login(a.user, a.pass) else a
                Repo.verify(account)
                Repo.signIn(account)
                onDone()
            } catch (e: PanelDenied) {
                error = panelMessage(e.code, e.message)
            } catch (e: PanelTemporary) {
                error = panelMessage(e.code, e.message)
            } catch (e: Exception) {
                error = S.ErrSignIn.f(e.message ?: S.Error.t)
            } finally {
                busy = false
            }
        }
    }

    fun submit() {
        if (user.isBlank() || pass.isBlank()) {
            error = S.NeedUserPass.t
            return
        }
        signIn(Account(Account.XTREAM, user = user.trim(), pass = pass.trim(), panel = true))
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Btn(S.OtherLanguage.t) { Lang.set(if (Lang.en) "ar" else "en") }
            }
            if (!adding) {
                // The users kept on this TV.
                Text(S.SavedUsers.t, style = txt(20, true, K.Accent))
                Text(S.ChooseUser.t, style = txt(15, color = K.Text2))
                saved.forEachIndexed { i, a ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .weight(1f)
                                .then(if (i == 0) Modifier.focusRequester(first) else Modifier)
                                .tvClick(RoundedCornerShape(14.dp), lift = false) { signIn(a) }
                                .background(Color(0xFF111112))
                                .border(1.5.dp, K.Accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIcon(R.drawable.ic_account, K.Accent, 24.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                if (a.kind == Account.M3U) "M3U" else a.user,
                                style = txt(18, true),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        val confirm = deleting?.let { Store.sameUser(it, a) } == true
                        Btn(if (confirm) S.ConfirmDelete.t else S.DeleteUser.t, primary = confirm) {
                            if (confirm) {
                                Repo.store.forgetAccount(a)
                                saved = Repo.store.accounts
                                deleting = null
                                if (saved.isEmpty()) adding = true
                            } else deleting = a
                        }
                    }
                }
                Btn(S.AddUser.t, primary = true) {
                    user = ""
                    pass = ""
                    error = null
                    deleting = null
                    adding = true
                }
            } else {
                Text(S.LoginHint.t, style = txt(16, color = K.Text2))
                Field(S.Username.t, user, KeyboardType.Text, modifier = Modifier.focusRequester(first)) { user = it }
                PasswordField(pass, showPass, { pass = it }) { showPass = !showPass }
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
                if (saved.isNotEmpty()) {
                    Btn(S.BackToUsers.t) {
                        error = null
                        adding = false
                    }
                }
            }
            if (busy && !adding) Text(S.SigningIn.t, style = txt(15, true, K.Accent))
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
private fun PasswordField(value: String, visible: Boolean, onChange: (String) -> Unit, onToggle: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(S.Password.t) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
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
        modifier = Modifier.fillMaxWidth()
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
        keyboardOptions = KeyboardOptions(keyboardType = type),
        colors = fieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}
