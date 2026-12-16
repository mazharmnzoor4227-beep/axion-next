package com.mazharansari.lumi
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.animateContentSize

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** 2.4: Developer tools run inside Axion's own Linux (Alpine in PRoot). Termux is not required. */
@Composable
fun DevToolsReal() {
    val p = pal; val scope = rememberCoroutineScope(); val ctx = LocalContext.current
    var agyCode by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        Linux.refresh(); Antigravity.refresh(); LinuxTools.refreshAll()
        // Real sign-in state on open (once per process), so the card and model picker agree.
        if (Linux.installed && Antigravity.installedVersion.isNotBlank()) Llm.ensureAntigravity()
        // Small manifest/API checks so an old Antigravity or Sculta shows its update right away,
        // without waiting for Check for updates. The apk tools are checked by that button (apk update).
        if (Linux.installed) { Antigravity.checkLatest(); LinuxTools.checkScultaLatest() }
    }
    Page("Developer tools") {
        ClassicNote("Real Linux on your phone — Alpine in a private sandbox (PRoot). The agent runs its commands here. Install only what you need: nothing is downloaded until you tap Install, and installs keep running in the background.",
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        SectionLabel("Axion Linux")
        Group {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Ic.Terminal, "Alpine Linux"); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Alpine Linux", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(if (Linux.installed) "Installed · Alpine " + Linux.releaseVersion + " · " + Linux.abi else if (Linux.prootOk()) "Not set up" else "Not available on this CPU (" + Linux.abi + ")",
                            color = if (Linux.installed) p.green else p.muted, fontSize = 13.sp)
                    }
                    if (Linux.installed && !Linux.busy) ClassicBadge("Ready", p.green)
                    if (!Linux.installed) PillButton(if (Linux.busy) "Setting up…" else "Set up Linux") { if (!Linux.busy) scope.launch { Linux.setup(); LinuxTools.refreshAll() } }
                    else PillButton("Remove", solid = false) { if (!Linux.busy) { Linux.remove(); LinuxTools.state.clear(); LinuxTools.available.clear(); LinuxTools.hasUpdate.clear(); LinuxTools.progress.clear(); LinuxTools.step.clear(); LinuxTools.error.clear(); LinuxTools.test.clear(); Antigravity.refresh() } }
                }
                if (Linux.busy || Linux.step.startsWith("Setup failed")) {
                    if (Linux.busy) LinearProgressIndicator(progress = { Linux.progress }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), color = p.text, trackColor = p.line)
                    if (Linux.busy) Text("Cancel", color = p.danger, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp).clickable { Linux.cancel() }.padding(vertical = 4.dp))
                    Text(Linux.step, color = if (Linux.step.startsWith("Setup failed")) p.danger else p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
                if (Linux.installed) {
                    Text("Tools come from Alpine's latest-stable branch: Install and Update always get today's latest stable version, and each tool shows its installed version.", color = p.muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
        if (Linux.log.isNotEmpty() && (!Linux.installed || Linux.busy)) LogBox(Linux.log)

        SectionLabel("Antigravity")
        Group {
            SRow("Antigravity accounts", Ic.AutoAwesome,
                sub = when {
                    Antigravity.signedIn == true -> "Signed in · several Google accounts, auto-switch on limits"
                    cliReadyAgy() -> "agy " + Antigravity.installedVersion + " installed · sign in with Google"
                    else -> "Several Google accounts, auto-switch on limits"
                }) { S.push(Screen.Page("antigravity")) }
        }
        if (Antigravity.log.isNotEmpty() && (Antigravity.busy || Antigravity.step.startsWith("Install failed"))) LogBox(Antigravity.log)

        if (Linux.installed) {
            AgentsSection()
            SectionLabel("Tools")
            Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(if (LinuxTools.busy) "Working…" else "Install all", modifier = Modifier.weight(1f)) { if (!LinuxTools.busy) scope.launch { LinuxTools.install(linuxTools.filter { !it.optional }.map { it.id }) } }
                    PillButton("Update all", solid = false, modifier = Modifier.weight(1f)) { if (!LinuxTools.busy) scope.launch { LinuxTools.updateAll() } }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Check updates", solid = false, modifier = Modifier.weight(1f)) { if (!LinuxTools.busy) scope.launch { LinuxTools.checkUpdates() } }
                    PillButton("Open terminal", solid = false, icon = Ic.Terminal, modifier = Modifier.weight(1f)) { S.push(Screen.Page("terminal")) }
                }
                if (LinuxTools.busy) PillButton("Cancel", solid = false, modifier = Modifier.fillMaxWidth()) { LinuxTools.cancel() }
            }
            LinuxTools.updates?.let { Text(it, color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) }
            linuxTools.groupBy { it.group }.forEach { (group, tools) ->
                SectionLabel(group)
                Group {
                    tools.forEachIndexed { i, t ->
                        if (i > 0) HorizontalDivider(Modifier.padding(start = 70.dp), 0.6.dp, p.line)
                        ToolRow(t,
                            onInstall = { if (!LinuxTools.busy) scope.launch { LinuxTools.install(listOf(t.id)) } },
                            onTest = { scope.launch { LinuxTools.testTool(t) } })
                    }
                }
            }
        }
        SectionLabel("Android apps (APK)")
        Group { Text("APK builds don't run on the phone. Axion builds Android apps on GitHub Actions: ask in chat, for example \"build my app APK\", after connecting GitHub.", color = p.muted, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(16.dp)) }
        Text("Linux runs Alpine Linux (various free licences) inside PRoot, which is GPL-2.0 licensed. Sculta (forma) is GPL-3.0 licensed.", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        Spacer(Modifier.height(24.dp))
    }
}

private fun cliReadyAgy() = Linux.installed && Antigravity.installedVersion.isNotBlank()

/** Same 42dp tile as LogoTile, for tools with no brand mark in Logos/BrandMarks (OpenSSH, curl, Bash):
 *  neutral surface, hairline border, one clean Keyline icon in black/white. No cartoon, no initials. */
@Composable
private fun IconTile(icon: ImageVector, name: String) {
    val p = pal; val shape = RoundedCornerShape(12.dp)
    Box(Modifier.size(42.dp).clip(shape).background(if (p.dark) Color(0xFF262624) else Color.White).border(0.5.dp, p.line, shape),
        contentAlignment = Alignment.Center) {
        Icon(icon, name, tint = p.text, modifier = Modifier.size(22.dp))
    }
}

/** The tool's own logo beside its name; icon tile only where no brand mark exists. */
@Composable
private fun ToolTile(t: LinuxTool) {
    if (t.slug.isNotBlank() && (Logos[t.slug] != null || BrandMarks.all.containsKey(t.slug))) LogoTile(t.slug, t.name, 42.dp)
    else IconTile(when (t.id) { "ssh" -> Ic.Key; "curl" -> Ic.Download; "bash" -> Ic.Terminal; "sculta" -> Ic.Blocks; else -> Ic.Code }, t.name)
}

/** One tool: logo, name, what it is for, honest status. While installing: percent, progress bar and
 *  the plain-words step (what package, how many of how many) — same clean style as the Antigravity card. */
@Composable
private fun ToolRow(t: LinuxTool, onInstall: () -> Unit, onTest: () -> Unit) {
    val p = pal
    val st = LinuxTools.state[t.id] ?: "Checking…"
    val prog = LinuxTools.progress[t.id]
    val installing = st == "Installing…" || prog != null
    val latest = LinuxTools.available[t.id]
    val update = LinuxTools.hasUpdate[t.id] == true && !installing
    // 3.0.1: progress lives inline. Once an install starts, the row gets a chevron; tapping it expands the
    // row in place with the real progress, step and the log lines of this install.
    var expanded by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var logFrom by remember { mutableIntStateOf(0) }
    LaunchedEffect(installing) { if (installing) { started = true; expanded = true } }
    val canExpand = started || installing || LinuxTools.error[t.id] != null
    Column(Modifier.animateContentSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolTile(t); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.name + if (t.optional) " · optional" else "", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    if (update) { Spacer(Modifier.width(8.dp)); ClassicBadge("Update", Color(0xFFF5A623)) }
                }
                if (t.desc.isNotBlank()) Text(t.desc, color = p.muted, fontSize = 12.sp)
                Text(when {
                    installing -> LinuxTools.step[t.id] ?: "Installing…"
                    st == "Checking…" -> st
                    st == "Not installed" -> st + (if (latest != null) " · latest " + latest else "")
                    else -> "Installed · " + st + when {
                        update -> ""
                        latest != null -> " · latest " + latest
                        else -> ""
                    }
                }, color = when {
                    installing -> p.text
                    st == "Not installed" || st == "Checking…" -> p.muted
                    update -> p.muted
                    else -> p.green
                }, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                if (update && latest != null)
                    Text("Update available · " + latest + " (you have " + st + ")", color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
            }
            when {
                installing && prog != null -> Text((prog * 100).toInt().toString() + "%", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                st == "Not installed" -> Column(horizontalAlignment = Alignment.End) { ClassicBadge("Not installed", p.muted); Spacer(Modifier.height(6.dp)); PillButton("Install", solid = false) { logFrom = LinuxTools.log.size; onInstall() } }
                update -> Column(horizontalAlignment = Alignment.End) { ClassicBadge("Update", Coral); Spacer(Modifier.height(6.dp)); PillButton("Update") { logFrom = LinuxTools.log.size; onInstall() } }
                st != "Checking…" -> ClassicBadge("Ready", p.green)
            }
            if (canExpand) {
                val rot by animateFloatAsState(if (expanded) 180f else 0f, Ax.tw(), label = "chev")
                IconBtn(Ic.KeyboardArrowDown, if (expanded) "Hide install details" else "Show install details", size = 44.dp, iconSize = 20.dp,
                    modifier = Modifier.padding(start = 4.dp).rotate(rot)) { expanded = !expanded }
            }
        }
        androidx.compose.animation.AnimatedVisibility(canExpand && expanded) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(Ax.rMd)).background(p.card2).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (installing) "Installing" else if (LinuxTools.error[t.id] != null) "Failed" else "Finished", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (installing && prog != null && prog > 0f) Text((prog.coerceIn(0f, 1f) * 100).toInt().toString() + "%", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                if (installing) {
                    if (prog != null && prog > 0f) LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp).clip(RoundedCornerShape(3.dp)), color = p.accent, trackColor = p.line, drawStopIndicator = {})
                    else LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp).clip(RoundedCornerShape(3.dp)), color = p.accent, trackColor = p.line)
                }
                Text((if (installing) LinuxTools.step[t.id] else LinuxTools.error[t.id] ?: LinuxTools.state[t.id]) ?: "", color = if (!installing && LinuxTools.error[t.id] != null) p.danger else p.muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 6.dp))
                val lines = LinuxTools.log.toList().drop(logFrom.coerceAtMost(LinuxTools.log.size)).takeLast(12)
                if (lines.isNotEmpty()) Column(Modifier.padding(top = 8.dp)) {
                    lines.forEach { Text(it, color = p.muted, fontSize = 11.sp, lineHeight = 15.sp, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
                if (installing) Text("Cancel", color = p.danger, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { LinuxTools.cancel() }.padding(horizontal = 4.dp, vertical = 6.dp))
            }
        }
        if (!installing) LinuxTools.error[t.id]?.let {
            Text(it, color = p.danger, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, start = 54.dp))
        }
        if (t.id == "sculta" && !installing && st != "Not installed" && st != "Checking…")
            Text("Agent usage: forma eval --strict --out model.glb --render model.png model.forma", color = p.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 6.dp, start = 54.dp))
        if (t.test != null && !installing && st != "Not installed" && st != "Checking…")
            Row(Modifier.padding(top = 8.dp, start = 54.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton("Test", solid = false) { onTest() }
                LinuxTools.test[t.id]?.let { r -> Text("  " + r, color = if (r.startsWith("Pass")) p.green else if (r.startsWith("Fail")) p.danger else p.muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
            }
    }
}

@Composable
private fun LogBox(lines: List<String>) {
    val p = pal; val scroll = rememberScrollState()
    LaunchedEffect(lines.size) { scroll.scrollTo(scroll.maxValue) }
    var open by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.card2)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { open = !open }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.Terminal, null, tint = p.muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(8.dp))
            Text((lines.lastOrNull() ?: "Log").take(80), color = p.muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace, maxLines = 1, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(if (open) "Hide log" else "Show log", color = p.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        if (open) Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).padding(start = 10.dp, end = 10.dp, bottom = 10.dp).verticalScroll(scroll)) {
            lines.toList().takeLast(200).forEach { Text(it, color = p.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, lineHeight = 15.sp) }
        }
    }
}
