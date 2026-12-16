package com.mazharansari.lumi

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import kotlin.math.sin

private data class GuideCue(
    val message: String,
    val fracX: Float,
    val fracY: Float,
    val gazeX: Float,
    val gazeY: Float,
    val mood: String = "warm",
    val activity: String = "idle",
)

@Composable
fun Onboarding28(onDone: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(S.nickname) }
    val connected = Llm.connected()
    fun granted(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    var micOk by remember { mutableStateOf(granted(Manifest.permission.RECORD_AUDIO)) }
    fun notifEnabled() = androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || granted("android.permission.POST_NOTIFICATIONS"))
    var notifOk by remember { mutableStateOf(notifEnabled()) }
    var notifAsked by remember { mutableStateOf(false) }
    fun openNotifSettings() { runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    val micL = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micOk = it }
    val notL = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        notifOk = ok && notifEnabled()
        val act = ctx as? android.app.Activity
        if (!ok && act != null && !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(act, "android.permission.POST_NOTIFICATIONS")) openNotifSettings()
    }
    fun askNotif() {
        when {
            Build.VERSION.SDK_INT >= 33 && !granted("android.permission.POST_NOTIFICATIONS") -> {
                val act = ctx as? android.app.Activity
                if (notifAsked && act != null && !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(act, "android.permission.POST_NOTIFICATIONS")) openNotifSettings()
                else { notifAsked = true; notL.launch("android.permission.POST_NOTIFICATIONS") }
            }
            else -> openNotifSettings()
        }
    }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { notifOk = notifEnabled(); micOk = granted(Manifest.permission.RECORD_AUDIO) } }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
    }
    fun finish() { S.flags["onboarded28"] = true; S.save(); onDone() }
    fun next() {
        when (step) {
            0 -> { val n = name.trim(); S.nickname = n; if (S.fullName.isBlank()) S.fullName = n; S.save(); step = 1 }
            1 -> step = 2
            2 -> step = 3
            else -> finish()
        }
    }
    BackHandler(step > 0) { step-- }

    val agyConnected = Antigravity.loginDone || Antigravity.signedIn == true
    val agyWorking = Linux.busy || Antigravity.busy || Antigravity.loginBusy
    val needLinux = step == 2 && !Linux.installed
    val needMic = step == 2 && Linux.installed && !micOk
    val needNotif = step == 2 && Linux.installed && micOk && !notifOk

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val imeOpen = imeBottomPx > 0
    val imeDp = with(density) { imeBottomPx.toDp() }

    val cue = when (step) {
        0 -> if (imeOpen) GuideCue(
            message = "Type your name and tap Done",
            fracX = 0.50f, fracY = 0.28f, gazeX = 0f, gazeY = 0.8f, mood = "warm", activity = "idle"
        ) else GuideCue(
            message = "Hi! Enter your name or tap Get started below",
            fracX = 0.68f, fracY = 0.67f, gazeX = -0.35f, gazeY = 0.85f, mood = "warm", activity = "idle"
        )
        1 -> when {
            agyWorking -> GuideCue(
                message = "Setting up Linux & Antigravity CLI…",
                fracX = 0.50f, fracY = 0.34f, gazeX = 0f, gazeY = 0.7f, mood = "curious", activity = "work"
            )
            agyConnected -> GuideCue(
                message = "Antigravity connected! Tap Continue",
                fracX = 0.68f, fracY = 0.72f, gazeX = -0.35f, gazeY = 0.85f, mood = "delighted", activity = "speak"
            )
            else -> GuideCue(
                message = "Tap Continue with Google to install CLI",
                fracX = 0.72f, fracY = 0.44f, gazeX = -0.45f, gazeY = 0.75f, mood = "curious", activity = "idle"
            )
        }
        2 -> when {
            needLinux -> GuideCue(
                message = "First, tap Install on Axion Linux",
                fracX = 0.72f, fracY = 0.44f, gazeX = -0.45f, gazeY = 0.75f, mood = "curious", activity = "idle"
            )
            needMic -> GuideCue(
                message = "Turn on Microphone for Voice & Live Calls",
                fracX = 0.74f, fracY = 0.57f, gazeX = -0.4f, gazeY = 0.7f, mood = "warm", activity = "idle"
            )
            needNotif -> GuideCue(
                message = "Enable Notifications for task alerts",
                fracX = 0.74f, fracY = 0.66f, gazeX = -0.4f, gazeY = 0.75f, mood = "curious", activity = "idle"
            )
            else -> GuideCue(
                message = "All permissions set! Tap Continue",
                fracX = 0.68f, fracY = 0.74f, gazeX = -0.35f, gazeY = 0.85f, mood = "delighted", activity = "speak"
            )
        }
        else -> GuideCue(
            message = "You're all set! Tap Start to meet your bots",
            fracX = 0.50f, fracY = 0.46f, gazeX = 0f, gazeY = 0.8f, mood = "delighted", activity = "speak"
        )
    }

    // Smooth non-bouncy step height (no animateContentSize() fighting imePadding()!)
    val targetContentHeight = when (step) {
        1 -> 410.dp
        2 -> 340.dp
        else -> 235.dp
    }
    val smoothContentHeight by animateDpAsState(
        targetValue = targetContentHeight,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "obSheetH"
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenW = maxWidth
        val screenH = maxHeight

        // Theme-matched Line Waves background (iridescent in Dark, lavender/indigo in Light)
        LineWavesBackground()

        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) Pill("Back") { step-- }
            Spacer(Modifier.weight(1f))
            if (step < 3) Pill("Skip") { finish() }
        }

        // Bottom sheet uses direct imePadding() without animateContentSize() so keyboard open/close is 1:1 silky smooth
        Column(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(pal.bg.copy(alpha = if (pal.dark) 0.82f else 0.88f))
                .border(0.6.dp, pal.text.copy(alpha = 0.14f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(180, easing = FastOutSlowInEasing)))
                        .using(SizeTransform(clip = false))
                },
                label = "ob",
                modifier = Modifier.fillMaxWidth().height(smoothContentHeight.coerceAtMost((screenH - imeDp - 160.dp).coerceAtLeast(160.dp)))
            ) { st ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    when (st) {
                        0 -> {
                            Title("Welcome to " + Brand.NAME)
                            Body("Chat, code, call and build with the AI models you choose. Your keys stay on this phone.")
                            Spacer(Modifier.height(16.dp))
                            Field(name, { name = it.take(40) }, "Your name (optional)")
                        }
                        1 -> {
                            Title("Connect Antigravity")
                            Body("Continue with Google connects Antigravity CLI directly. No key to paste here; provider keys live in Settings, Providers.")
                            Spacer(Modifier.height(14.dp))
                            var code by remember { mutableStateOf("") }
                            LaunchedEffect(Unit) { Linux.refresh(); Antigravity.refresh() }
                            val agyReady = Linux.installed && Antigravity.installedVersion.isNotBlank()
                            val highlightAgy = !agyConnected && !agyWorking
                            Box {
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                    .background(pal.text.copy(alpha = 0.08f))
                                    .border(if (highlightAgy) 1.5.dp else 0.6.dp, if (highlightAgy) pal.accent else pal.text.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                                    .clickable(enabled = !Linux.busy && !Antigravity.busy && !Antigravity.loginBusy) {
                                        scope.launch {
                                            if (!Linux.installed) Linux.setup()
                                            if (Linux.installed && Antigravity.installedVersion.isBlank()) Antigravity.install()
                                            if (Linux.installed && Antigravity.installedVersion.isNotBlank()) {
                                                Antigravity.startLogin()
                                                if (Antigravity.loginUrl.isNotBlank()) openUrl(ctx, Antigravity.loginUrl)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LogoTile("antigravity", "Antigravity", 44.dp)
                                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                        Text("Continue with Google", color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                        Text(when {
                                            Antigravity.loginDone || Antigravity.signedIn == true -> "Connected to Antigravity"
                                            Antigravity.loginUrl.isNotBlank() -> "Browser opened — sign in, copy the code, paste it below"
                                            Linux.busy -> Linux.step.ifBlank { "Setting up Linux..." }
                                            Antigravity.busy -> Antigravity.step.ifBlank { "Installing Antigravity CLI..." }
                                            agyReady -> "Antigravity CLI ready"
                                            Linux.installed -> "Installs Antigravity CLI, then Google sign-in"
                                            else -> "Sets up Linux (about 4 MB), then Antigravity"
                                        }, color = if (Antigravity.loginDone || Antigravity.signedIn == true) pal.green else pal.muted, fontSize = 13.sp, lineHeight = 17.sp)
                                    }
                                    if (Linux.busy || Antigravity.busy || Antigravity.loginBusy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = pal.text)
                                    else Text(if (Antigravity.loginDone || Antigravity.signedIn == true) "Done" else "Open", color = if (highlightAgy) pal.accent else pal.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (highlightAgy) GuideArrowBadge("Tap to install", Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = (-10).dp))
                            }
                            if (Linux.busy) LinearProgressIndicator(progress = { Linux.progress }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), color = pal.accent)
                            if (Antigravity.busy) LinearProgressIndicator(progress = { Antigravity.progress }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), color = pal.accent)
                            val stepMsg = when {
                                Antigravity.loginStep.isNotBlank() -> Antigravity.loginStep
                                Antigravity.step.isNotBlank() && (Antigravity.busy || Antigravity.step.startsWith("Install failed")) -> Antigravity.step
                                else -> ""
                            }
                            if (stepMsg.isNotBlank()) Text(stepMsg, color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp))
                            if (Antigravity.loginUrl.isNotBlank() && !Antigravity.loginDone) {
                                Spacer(Modifier.height(12.dp))
                                Field(code, { code = it.trim() }, "Paste the code from Google")
                                Spacer(Modifier.height(10.dp))
                                Button({ scope.launch { Antigravity.submitCode(code) } }, Modifier.fillMaxWidth().height(50.dp),
                                    enabled = code.isNotBlank() && !Antigravity.loginBusy, shape = RoundedCornerShape(Ax.rBtn),
                                    colors = ButtonDefaults.buttonColors(containerColor = pal.text, contentColor = pal.bg)) {
                                    Text(if (Antigravity.loginBusy) "Connecting..." else "Connect", color = pal.bg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                                Text("Open sign-in page again", color = pal.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { openUrl(ctx, Antigravity.loginUrl) }.padding(vertical = 8.dp, horizontal = 6.dp))
                            }
                            Text("Needs an eligible Google account. If Google says the account is not eligible, that is Google's decision.",
                                color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Maybe later", color = pal.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { step = 2 }.padding(vertical = 8.dp, horizontal = 6.dp))
                        }
                        2 -> {
                            Title("Set up")
                            Body("Linux powers Antigravity and developer tools. Permissions are optional.")
                            Spacer(Modifier.height(14.dp))
                            Box {
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.text.copy(alpha = 0.08f))
                                    .border(if (needLinux) 1.5.dp else 0.6.dp, if (needLinux) pal.accent else pal.text.copy(alpha = 0.16f), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text("Set up Linux", color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                        Text(when { Linux.installed -> "Installed and ready"; Linux.busy -> Linux.step.ifBlank { "Setting up..." }; else -> "Alpine Linux, about 4 MB download" }, color = if (Linux.installed) pal.green else pal.muted, fontSize = 13.sp, lineHeight = 17.sp) }
                                    if (Linux.installed) Text("Done", color = pal.green, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    else if (Linux.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = pal.text)
                                    else Text("Install", color = pal.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { Llm.bg.launch { Linux.setup() } }.padding(6.dp))
                                }
                                if (needLinux) GuideArrowBadge("1. Install Linux", Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = (-10).dp))
                            }
                            if (Linux.busy) {
                                LinearProgressIndicator(progress = { Linux.progress }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), color = pal.accent)
                                Text((Linux.progress * 100).toInt().toString() + "%", color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            PermRow("Microphone", "Voice input and calls", micOk, highlight = needMic, badge = if (needMic) "2. Allow Mic" else null) { micL.launch(Manifest.permission.RECORD_AUDIO) }
                            PermRow("Notifications", "Tell you when long tasks finish", notifOk, highlight = needNotif, badge = if (needNotif) "3. Allow Alerts" else null) { askNotif() }
                        }
                        else -> {
                            Title(if (S.nickname.isNotBlank()) "You are all set, " + S.nickname else "You are all set")
                            Body(if (Llm.connected().isNotEmpty()) "Your models are connected. Start a chat, call, or create a bot with its own memory." else "You can add a key any time in Settings, Providers.")
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.Center) {
                repeat(4) { i ->
                    val w by animateDpAsState(if (i == step) 22.dp else 6.dp, Ax.spring(), label = "dot")
                    Box(Modifier.padding(horizontal = 3.dp).size(w, 6.dp).clip(RoundedCornerShape(3.dp)).background(if (i <= step) pal.text else pal.muted.copy(alpha = 0.3f))) }
            }
            val highlightPrimary = !imeOpen && (step == 0 || step == 3 || (step == 1 && agyConnected) || (step == 2 && !needLinux && !needMic && !needNotif))
            Box {
                Button({ next() }, Modifier.fillMaxWidth().height(52.dp)
                    .then(if (highlightPrimary) Modifier.border(2.dp, pal.accent, RoundedCornerShape(Ax.rBtn)) else Modifier),
                    shape = RoundedCornerShape(Ax.rBtn),
                    colors = ButtonDefaults.buttonColors(containerColor = pal.text, contentColor = pal.bg)) {
                    Text(when { step == 0 -> "Get started"; step == 1 && connected.isEmpty() -> "Skip for now"; step == 3 -> "Start"; else -> "Continue" }, color = pal.bg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                if (highlightPrimary) GuideArrowBadge("Tap here", Modifier.align(Alignment.TopStart).offset(x = 18.dp, y = (-12).dp))
            }
        }

        // Roaming Real 3D Visi Bot Guide (GPU-smooth graphicsLayer bobbing + IME-safe positioning)
        val botSize = 112.dp
        val targetX by animateDpAsState(
            targetValue = (screenW * cue.fracX - botSize / 2).coerceIn(8.dp, screenW - botSize - 8.dp),
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            label = "obBotX"
        )
        val rawTargetY = (screenH * cue.fracY - botSize - (imeDp * 0.45f)).coerceIn(52.dp, screenH - botSize - 64.dp)
        val targetY by animateDpAsState(
            targetValue = rawTargetY,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            label = "obBotY"
        )

        Column(
            modifier = Modifier
                .offset(x = targetX, y = targetY - 44.dp)
                .graphicsLayer {
                    translationY = sin(AvatarClock.t * 2.4f) * 5f * density.density
                }
                .widthIn(max = 196.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .shadow(8.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(pal.card.copy(alpha = 0.94f))
                    .border(1.2.dp, pal.accent, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = cue.message,
                    color = pal.text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(2.dp))
            BotAvatar(
                i = LUMI_AVATAR,
                size = botSize,
                state = if (cue.activity == "work" || cue.activity == "speak") BotState.WORKING else BotState.DEFAULT,
                gazeX = cue.gazeX,
                gazeY = cue.gazeY,
            )
        }
    }
}

@Composable
private fun GuideArrowBadge(text: String, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    Text(
        text = text,
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .graphicsLayer {
                translationY = sin(AvatarClock.t * 4.2f) * 3.5f * density.density
            }
            .clip(RoundedCornerShape(50))
            .background(pal.accent)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    )
}

@Composable private fun Title(t: String) = Text(t, color = pal.text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp, letterSpacing = (-0.6).sp)
@Composable private fun Body(t: String) = Text(t, color = pal.muted, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp))
@Composable private fun Pill(t: String, on: () -> Unit) = Text(t, color = Color.White, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)).clickable(onClick = on).padding(horizontal = 14.dp, vertical = 7.dp))
@Composable private fun Field(v: String, set: (String) -> Unit, hint: String) = OutlinedTextField(v, set,
    Modifier.fillMaxWidth().background(pal.bg.copy(alpha = 0.55f), RoundedCornerShape(14.dp)), singleLine = true,
    placeholder = { Text(hint, color = pal.muted) }, shape = RoundedCornerShape(14.dp),
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = pal.text, unfocusedTextColor = pal.text, focusedBorderColor = pal.text, unfocusedBorderColor = pal.muted.copy(alpha = 0.4f), cursorColor = pal.text))
@Composable private fun PermRow(t: String, d: String, on: Boolean, highlight: Boolean = false, badge: String? = null, ask: () -> Unit) = Box(Modifier.padding(vertical = 4.dp)) {
    Row(Modifier.fillMaxWidth()
        .heightIn(min = Ax.rowH)
        .clip(RoundedCornerShape(Ax.rMd))
        .background(pal.card)
        .border(if (highlight) 1.4.dp else Ax.hair, if (highlight) pal.accent else pal.line, RoundedCornerShape(Ax.rMd))
        .padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(t, color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.Medium); Text(d, color = pal.muted, fontSize = 13.sp) }
        Switch(on, { if (!on) ask() }, colors = SwitchDefaults.colors(checkedTrackColor = pal.text, checkedThumbColor = pal.bg))
    }
    if (badge != null) GuideArrowBadge(badge, Modifier.align(Alignment.TopStart).offset(x = 10.dp, y = (-8).dp))
}
