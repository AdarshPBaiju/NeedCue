package com.shoppingassistant.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun AccountMenu(
    accounts: List<AuthAccount>,
    accent: Color,
    font: FontFamily,
    reduceMotion: Boolean,
    onDismiss: () -> Unit,
    onSwitch: (String) -> Unit,
    onAddAccount: () -> Unit,
    onManageAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestSignOut: () -> Unit,
) {
    val palette = LocalUiPalette.current
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    val close = { shown.targetState = false }
    if (!shown.targetState && shown.isIdle) {
        LaunchedEffect(Unit) { onDismiss() }
    }

    val active = accounts.firstOrNull { it.active }

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(shown, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.30f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = close,
                        ),
                )
            }

            AnimatedVisibility(
                shown,
                modifier = Modifier.align(Alignment.TopEnd),
                enter = if (reduceMotion) fadeIn(tween(100))
                else fadeIn(tween(160)) + scaleIn(tween(220), initialScale = 0.88f, transformOrigin = TransformOrigin(1f, 0f)),
                exit = if (reduceMotion) fadeOut(tween(90))
                else fadeOut(tween(130)) + scaleOut(tween(150), targetScale = 0.92f, transformOrigin = TransformOrigin(1f, 0f)),
            ) {
                Column(
                    Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .shadow(22.dp, RoundedCornerShape(26.dp))
                        .clip(RoundedCornerShape(26.dp))
                        .background(palette.card)
                        .border(1.dp, palette.outline, RoundedCornerShape(26.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {}
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 18.dp),
                ) {
                    TextLabel(
                        text = if (active != null) "Switch account" else "Account",
                        size = 20.sp,
                        color = palette.ink,
                        weight = FontWeight.SemiBold,
                        font = font,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    TextLabel(
                        text = active?.email ?: "Using guest mode on this device",
                        size = 13.sp,
                        color = palette.muted,
                        font = font,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
                    )

                    accounts.forEach { acc ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSwitch(acc.id)
                                    close()
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (acc.active) accent else palette.raised),
                                contentAlignment = Alignment.Center,
                            ) {
                                TextLabel(
                                    text = acc.name.take(1).uppercase(),
                                    size = 16.sp,
                                    color = if (acc.active) onAccent(accent) else palette.ink,
                                    weight = FontWeight.Bold,
                                    font = font,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextLabel(acc.name, 15.sp, palette.ink, FontWeight.SemiBold, font = font, maxLines = 1)
                                TextLabel(acc.email, 12.sp, palette.muted, font = font, maxLines = 1)
                            }
                            if (acc.active) {
                                Icon(Icons.Rounded.Check, null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(palette.outline))
                    Spacer(Modifier.height(6.dp))

                    AccountMenuRow(
                        icon = Icons.Rounded.PersonAddAlt1,
                        label = if (accounts.isEmpty()) "Sign in or create account" else "Add another account",
                        font = font,
                    ) {
                        close()
                        onAddAccount()
                    }
                    if (active != null) {
                        AccountMenuRow(Icons.Rounded.ManageAccounts, "Profile & accounts", font) {
                            close()
                            onManageAccount()
                        }
                    }
                    AccountMenuRow(Icons.Rounded.Tune, "Appearance & feel", font) {
                        close()
                        onOpenSettings()
                    }
                    if (active != null) {
                        AccountMenuRow(Icons.AutoMirrored.Rounded.Logout, "Sign out", font, tint = Color(0xFFE55353)) {
                            close()
                            onRequestSignOut()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    label: String,
    font: FontFamily,
    tint: Color = Ink,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        TextLabel(label, 14.sp, tint, FontWeight.Medium, font = font)
    }
}

@Composable
internal fun AuthPage(
    existingAccountsCount: Int,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onSignIn: (email: String, password: String) -> Result<AuthAccount>,
    onSignUp: (name: String, email: String, password: String) -> Result<AuthAccount>,
    onGuest: () -> Unit,
    onSuccess: (AuthAccount, created: Boolean) -> Unit,
) {
    var createMode by rememberSaveable { mutableStateOf(existingAccountsCount == 0) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        val result = if (createMode) onSignUp(name, email, password) else onSignIn(email, password)
        result.onSuccess { account ->
            errorMessage = null
            onSuccess(account, createMode)
        }.onFailure { err ->
            errorMessage = err.message ?: "Could not complete request"
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubPageHeader(
            title = if (createMode) "Create account" else "Sign in",
            subtitle = if (createMode) "Save your shopping profile locally on this device." else "Welcome back to your saved shopping lists.",
            font = font,
            weight = weight,
        )

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Card)
                .border(1.dp, Outline, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(false to "Sign in", true to "Create account").forEach { (isCreate, label) ->
                val active = createMode == isCreate
                val bg by animateColorAsState(if (active) accent else Color.Transparent, tween(160), label = "auth-tab-bg")
                val fg by animateColorAsState(if (active) onAccent(accent) else Muted, tween(160), label = "auth-tab-fg")
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable {
                            createMode = isCreate
                            errorMessage = null
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextLabel(label, 14.sp, fg, FontWeight.SemiBold, font = font)
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Card)
                .border(1.dp, Outline, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (createMode) {
                GlassInput(
                    value = name,
                    onValue = { name = it; errorMessage = null },
                    hint = "Your name",
                    accent = accent,
                    font = font,
                    modifier = Modifier.fillMaxWidth(),
                    imeAction = ImeAction.Next,
                )
            }
            GlassInput(
                value = email,
                onValue = { email = it; errorMessage = null },
                hint = "Email address",
                accent = accent,
                font = font,
                modifier = Modifier.fillMaxWidth(),
                imeAction = ImeAction.Next,
                keyboardType = KeyboardType.Email,
            )
            PasswordInput(
                value = password,
                onValue = { password = it; errorMessage = null },
                visible = passwordVisible,
                onToggleVisible = { passwordVisible = !passwordVisible },
                hint = if (createMode) "Password (4+ characters)" else "Password",
                accent = accent,
                font = font,
                onDone = ::submit,
            )

            errorMessage?.let { msg ->
                TextLabel(msg, 13.sp, Color(0xFFE55353), FontWeight.Medium, font = font)
            }

            Spacer(Modifier.height(2.dp))
            AccentButton(
                text = if (createMode) "Create account" else "Sign in",
                accent = accent,
                font = font,
                modifier = Modifier.fillMaxWidth(),
                onClick = ::submit,
            )
        }

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Card)
                .border(1.dp, Outline, RoundedCornerShape(16.dp))
                .clickable(onClick = onGuest)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextLabel("Continue as guest", 14.sp, Ink, FontWeight.Medium, font = font)
        }
    }
}

@Composable
private fun PasswordInput(
    value: String,
    onValue: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    hint: String,
    accent: Color,
    font: FontFamily,
    onDone: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardRaised)
            .border(1.dp, Outline, RoundedCornerShape(16.dp))
            .padding(start = 15.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            singleLine = true,
            cursorBrush = SolidColor(accent),
            textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontFamily = font),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Password),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) TextLabel(hint, 15.sp, Muted, font = font)
                    inner()
                }
            },
        )
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleVisible),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (visible) "Hide password" else "Show password",
                tint = Muted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun AccountPage(
    accounts: List<AuthAccount>,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onSwitch: (String) -> Unit,
    onUpdateProfile: (id: String, name: String, email: String) -> Result<AuthAccount>,
    onRequestRemove: (AuthAccount) -> Unit,
    onRequestSignOut: () -> Unit,
    onAddAccount: () -> Unit,
) {
    val active = accounts.firstOrNull { it.active }
    var name by rememberSaveable(active?.id) { mutableStateOf(active?.name.orEmpty()) }
    var email by rememberSaveable(active?.id) { mutableStateOf(active?.email.orEmpty()) }
    var feedback by rememberSaveable(active?.id) { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubPageHeader(
            title = "Profile & accounts",
            subtitle = active?.email ?: "No active profile signed in",
            font = font,
            weight = weight,
        )

        if (active != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Card)
                    .border(1.dp, Outline, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextLabel(active.name.take(1).uppercase(), 20.sp, onAccent(accent), FontWeight.Bold, font = font)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        TextLabel(active.name, 17.sp, Ink, FontWeight.SemiBold, font = font)
                        TextLabel("Active profile", 12.sp, accent, FontWeight.Medium, font = font)
                    }
                }
                GlassInput(name, { name = it; feedback = null }, "Display name", accent, font, Modifier.fillMaxWidth(), imeAction = ImeAction.Next)
                GlassInput(email, { email = it; feedback = null }, "Email address", accent, font, Modifier.fillMaxWidth(), keyboardType = KeyboardType.Email)
                feedback?.let { msg ->
                    TextLabel(msg, 13.sp, Color(0xFFE55353), FontWeight.Medium, font = font)
                }
                AccentButton("Save profile", accent, font, Modifier.fillMaxWidth()) {
                    onUpdateProfile(active.id, name, email)
                        .onSuccess {
                            feedback = null
                            AppPills.done("Profile updated")
                        }
                        .onFailure { err -> feedback = err.message }
                }
            }
        }

        TextLabel("Saved accounts", 13.sp, Muted, FontWeight.SemiBold, font = font, modifier = Modifier.padding(start = 4.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Card)
                .border(1.dp, Outline, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (accounts.isEmpty()) {
                TextLabel("No saved accounts yet.", 14.sp, Muted, font = font, modifier = Modifier.padding(vertical = 12.dp))
            } else {
                accounts.forEach { acc ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSwitch(acc.id) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (acc.active) accent else CardRaised),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextLabel(
                                acc.name.take(1).uppercase(),
                                15.sp,
                                if (acc.active) onAccent(accent) else Ink,
                                FontWeight.Bold,
                                font = font,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            TextLabel(acc.name, 15.sp, Ink, FontWeight.SemiBold, font = font, maxLines = 1)
                            TextLabel(acc.email, 12.sp, Muted, font = font, maxLines = 1)
                        }
                        if (acc.active) {
                            Icon(Icons.Rounded.Check, null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { onRequestRemove(acc) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove account", tint = Muted, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card)
                .border(1.dp, Outline, RoundedCornerShape(18.dp))
                .clickable(onClick = onAddAccount)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.PersonAddAlt1, null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            TextLabel("Add another account", 15.sp, Ink, FontWeight.Medium, Modifier.weight(1f), font = font)
            Icon(Icons.Rounded.ChevronRight, null, tint = Muted, modifier = Modifier.size(19.dp))
        }

        if (active != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFE55353).copy(alpha = 0.12f))
                    .border(1.dp, Color(0xFFE55353).copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onRequestSignOut)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                TextLabel("Sign out", 14.sp, Color(0xFFE55353), FontWeight.SemiBold, font = font)
            }
        }
    }
}
