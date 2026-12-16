package com.mazharansari.lumi

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Local zero-token toolpack inside Axion Linux for all specialist bots:
 * - Video Editor (ffmpeg-based video_edit, inspired by misbahsy/video-audio-mcp & beambuilder/ffmpeg-mcp-server)
 * - Motion Graphic (motion_render HTML/SVG/frame-to-MP4/GIF compiler)
 * - Designer (design_svg_render SVG-to-PNG validator & renderer, inspired by adamryczkowski/SVG-MCP)
 * - Scraping & Leads (web_scrape_leads compact email/phone/social/markdown extractor)
 * - Toolpack Installer (install_github_toolpack to clone & wire GitHub MCP/CLI repos into /opt/axion-tools)
 */
object BotToolpack {

    private fun ensureLinuxAndPkgs(pkgs: String): String? {
        Linux.refresh()
        if (!Linux.installed) {
            ToolRun.live("Setting up Axion Linux…")
            if (!kotlinx.coroutines.runBlocking { Linux.setup() }) return "Could not set up Axion Linux. Check internet and try again."
        }
        val check = Linux.exec("command -v ffmpeg >/dev/null 2>&1 && command -v python3 >/dev/null 2>&1 && echo OK", 20)
        if (!check.second.contains("OK")) {
            ToolRun.live("Installing $pkgs in Axion Linux…")
            val (c, o) = Linux.exec("apk update && apk add --no-cache $pkgs", 300) { ToolRun.live(it) }
            if (c != 0) return "Package install failed (exit $c): ${o.takeLast(400)}"
        }
        return null
    }

    fun tools(): List<ToolDef> = listOf(
        ToolDef(
            name = "video_edit",
            desc = "Edit video or audio locally using FFmpeg in Axion Linux (zero LLM token cost). Operations: trim, speed, concat, aspect_ratio, text_overlay, watermark, remove_silence, extract_audio, subtitles, custom. Automatically installs ffmpeg if missing.",
            schema = ToolRun.schema(
                "project" to "str:Project folder name under /projects",
                "operation" to "str:trim|speed|concat|aspect_ratio|text_overlay|watermark|remove_silence|extract_audio|subtitles|custom",
                "input" to "str:Input file path (relative to /projects/<project> or absolute)",
                "output" to "str:Output filename (e.g. edited.mp4)",
                "params" to "str:Operation args, e.g. 'start=00:00:05 end=00:00:20' or 'speed=1.5' or 'ratio=9:16' or 'text=Hello' or raw ffmpeg args for custom",
                required = listOf("project", "operation", "input", "output")
            ),
            group = "Video",
            approval = "auto"
        ) { a ->
            val proj = ProjectMeta.key(a.getString("project"))
            val op = a.getString("operation").lowercase().trim()
            val inp = a.getString("input").trim()
            val out = a.getString("output").trim().ifBlank { "output.mp4" }
            val params = a.optString("params", "").trim()
            withContext(Dispatchers.IO) {
                ensureLinuxAndPkgs("ffmpeg python3")?.let { return@withContext it }
                val dir = "/projects/$proj"
                Linux.exec("mkdir -p '$dir'", 10)
                val py = """
import os, re, shlex, subprocess, sys
dir_p = ${JSONObject.quote(dir)}
op = ${JSONObject.quote(op)}
inp = ${JSONObject.quote(inp)}
out = ${JSONObject.quote(out)}
raw_p = ${JSONObject.quote(params)}
if not os.path.isabs(inp): inp = os.path.join(dir_p, inp)
if not os.path.isabs(out): out = os.path.join(dir_p, out)
kv = {}
for tok in shlex.split(raw_p):
    if '=' in tok:
        k, v = tok.split('=', 1)
        kv[k.lower()] = v
cmd = ['ffmpeg', '-y', '-i', inp]
if op == 'trim':
    st = kv.get('start', '00:00:00')
    en = kv.get('end', '')
    cmd = ['ffmpeg', '-y', '-ss', st, '-i', inp]
    if en: cmd += ['-to', en]
    cmd += ['-c', 'copy', out]
elif op == 'speed':
    spd = float(kv.get('speed', '1.5'))
    pts = 1.0 / max(0.25, min(4.0, spd))
    cmd += ['-filter:v', f'setpts={pts:.4f}*PTS', '-filter:a', f'atempo={min(2.0, max(0.5, spd)):.2f}', out]
elif op == 'aspect_ratio':
    r = kv.get('ratio', '9:16')
    w, h = ('1080', '1920') if r == '9:16' else ('1080', '1080') if r == '1:1' else ('1920', '1080')
    cmd += ['-vf', f'scale={w}:{h}:force_original_aspect_ratio=decrease,pad={w}:{h}:(ow-iw)/2:(oh-ih)/2:black', '-c:a', 'copy', out]
elif op == 'remove_silence':
    cmd += ['-af', 'silenceremove=stop_periods=-1:stop_duration=0.6:stop_threshold=-38dB', '-c:v', 'copy', out]
elif op == 'extract_audio':
    cmd += ['-vn', '-acodec', 'libmp3lame', '-q:a', '2', out]
elif op == 'text_overlay':
    txt = kv.get('text', 'Axion').replace("'", "\\'")
    cmd += ['-vf', f"drawtext=text='{txt}':fontcolor=white:fontsize=48:x=(w-text_w)/2:y=h-120:box=1:boxcolor=black@0.5:boxborderw=10", '-c:a', 'copy', out]
elif op == 'subtitles':
    srt = kv.get('srt', os.path.join(dir_p, 'subs.srt'))
    cmd += ['-vf', f"subtitles={srt}", '-c:a', 'copy', out]
elif op == 'concat':
    lst = os.path.join(dir_p, '_concat.txt')
    files = [x.strip() for x in raw_p.split(',') if x.strip()]
    with open(lst, 'w') as f:
        f.write(f"file '{inp}'\n")
        for x in files:
            p = x if os.path.isabs(x) else os.path.join(dir_p, x)
            f.write(f"file '{p}'\n")
    cmd = ['ffmpeg', '-y', '-f', 'concat', '-safe', '0', '-i', lst, '-c', 'copy', out]
elif op == 'custom':
    cmd = ['ffmpeg', '-y', '-i', inp] + shlex.split(raw_p) + [out]
else:
    cmd += [out]
p = subprocess.run(cmd, capture_output=True, text=True)
print('EXIT:', p.returncode)
print('OUT:', out)
if p.returncode != 0:
    print(p.stderr[-800:])
""".trimIndent()
                val (c, res) = Linux.exec("python3 - << 'PYEOF'\n$py\nPYEOF", 300) { ToolRun.live(it) }
                if (c != 0) "video_edit failed (exit $c): ${res.takeLast(600)}" else res.takeLast(1200)
            }
        },

        ToolDef(
            name = "motion_render",
            desc = "Generate animated motion graphics (MP4 or GIF) locally in Axion Linux from a Python/Pillow/SVG frame-drawing script or mathematical animation, compiled with FFmpeg. Zero cloud token cost.",
            schema = ToolRun.schema(
                "project" to "str:Project folder name under /projects",
                "name" to "str:Output name without extension (e.g. intro_motion)",
                "python_frames_script" to "str:Python script that writes PNG frames to ./frames/frame_%04d.png (use Pillow Image/ImageDraw/ImageFont). Variables W, H, FPS, FRAMES_DIR are pre-set.",
                "fps" to "int:Frames per second (default 30)",
                "format" to "str:mp4 or gif (default mp4)",
                required = listOf("project", "name", "python_frames_script")
            ),
            group = "Motion",
            approval = "auto"
        ) { a ->
            val proj = ProjectMeta.key(a.getString("project"))
            val name = a.getString("name").replace(Regex("[^A-Za-z0-9._-]"), "-").ifBlank { "motion" }
            val script = a.getString("python_frames_script")
            val fps = a.optInt("fps", 30).coerceIn(10, 60)
            val fmt = if (a.optString("format", "mp4").lowercase() == "gif") "gif" else "mp4"
            withContext(Dispatchers.IO) {
                ensureLinuxAndPkgs("ffmpeg python3 py3-pillow")?.let { return@withContext it }
                val dir = "/projects/$proj"
                val framesDir = "$dir/_frames_$name"
                val outFile = "$dir/$name.$fmt"
                Linux.exec("mkdir -p '$framesDir'", 10)
                val fullPy = """
import os, math
from PIL import Image, ImageDraw, ImageFont
W, H, FPS = 1080, 1080, $fps
FRAMES_DIR = ${JSONObject.quote(framesDir)}
os.makedirs(FRAMES_DIR, exist_ok=True)
$script
""".trimIndent()
                val (c1, o1) = Linux.exec("cat << 'PYEOF' > '$dir/_render_$name.py'\n$fullPy\nPYEOF\npython3 '$dir/_render_$name.py'", 240) { ToolRun.live(it) }
                if (c1 != 0) return@withContext "Frame script failed (exit $c1):\n${o1.takeLast(800)}"
                val ffCmd = if (fmt == "gif") {
                    "ffmpeg -y -framerate $fps -i '$framesDir/frame_%04d.png' -vf 'fps=$fps,scale=720:-1:flags=lanczos' '$outFile'"
                } else {
                    "ffmpeg -y -framerate $fps -i '$framesDir/frame_%04d.png' -c:v libx264 -pix_fmt yuv420p -movflags +faststart '$outFile'"
                }
                val (c2, o2) = Linux.exec(ffCmd, 180) { ToolRun.live(it) }
                if (c2 != 0) return@withContext "FFmpeg encode failed (exit $c2):\n${o2.takeLast(600)}"
                Linux.exec("rm -rf '$framesDir'", 10)
                "Rendered motion graphic: $outFile"
            }
        },

        ToolDef(
            name = "design_svg_render",
            desc = "Validate SVG code and render it locally to a crisp PNG in Axion Linux (zero image-gen token cost). Ideal for logos, icons, UI mockups, and brand marks.",
            schema = ToolRun.schema(
                "project" to "str:Project folder name under /projects",
                "name" to "str:Asset name without extension",
                "svg_code" to "str:Complete valid <svg>...</svg> markup",
                "width" to "int:Output PNG width in pixels (default 1024)",
                required = listOf("project", "name", "svg_code")
            ),
            group = "Design",
            approval = "auto"
        ) { a ->
            val proj = ProjectMeta.key(a.getString("project"))
            val name = a.getString("name").replace(Regex("[^A-Za-z0-9._-]"), "-").ifBlank { "design" }
            val svg = a.getString("svg_code")
            val w = a.optInt("width", 1024).coerceIn(64, 4096)
            withContext(Dispatchers.IO) {
                ensureLinuxAndPkgs("librsvg python3")?.let { return@withContext it }
                val dir = "/projects/$proj"
                val svgPath = "$dir/$name.svg"
                val pngPath = "$dir/$name.png"
                Linux.exec("mkdir -p '$dir'", 10)
                val (c, o) = Linux.exec("cat << 'SVGEOF' > '$svgPath'\n$svg\nSVGEOF\nrsvg-convert -w $w '$svgPath' -o '$pngPath'", 60)
                if (c != 0) "SVG render failed (exit $c): ${o.takeLast(400)}"
                else "Saved vector & PNG:\n$svgPath\n$pngPath"
            }
        },

        ToolDef(
            name = "web_scrape_leads",
            desc = "Fetch a webpage locally in Axion Linux and extract clean leads (emails, phones, social links, headings, and compact text) using Python — saves 90% LLM tokens vs raw HTML.",
            schema = ToolRun.schema(
                "url" to "str:Target URL (https://...)",
                "max_chars" to "int:Max clean text characters to return (default 2500)",
                required = listOf("url")
            ),
            group = "Leads",
            approval = "auto"
        ) { a ->
            val url = a.getString("url").trim()
            val maxC = a.optInt("max_chars", 2500).coerceIn(500, 8000)
            withContext(Dispatchers.IO) {
                ensureLinuxAndPkgs("curl python3")?.let { return@withContext it }
                val py = """
import re, html, urllib.request
url = ${JSONObject.quote(url)}
req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
raw = urllib.request.urlopen(req, timeout=15).read().decode('utf-8', 'ignore')
emails = sorted(set(re.findall(r'[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}', raw)))[:25]
phones = sorted(set(re.findall(r'(?:\+?\d[\d\s\-()]{7,16}\d)', raw)))[:20]
socials = sorted(set(re.findall(r'https?://(?:www\.)?(?:linkedin\.com|instagram\.com|facebook\.com|x\.com|twitter\.com|github\.com|youtube\.com)/[^\s"\'<>]+', raw)))[:20]
clean = re.sub(r'(?is)<(script|style|noscript|svg).*?>.*?</\1>', ' ', raw)
clean = html.unescape(re.sub(r'<[^>]+>', ' ', clean))
clean = re.sub(r'\s+', ' ', clean).strip()[:$maxC]
print('EMAILS:', ', '.join(emails) if emails else 'none')
print('PHONES:', ', '.join(phones) if phones else 'none')
print('SOCIALS:', '\n'.join(socials) if socials else 'none')
print('SUMMARY_TEXT:', clean)
""".trimIndent()
                val (c, o) = Linux.exec("python3 - << 'PYEOF'\n$py\nPYEOF", 30)
                if (c != 0) "Scrape failed (exit $c): ${o.takeLast(500)}" else o
            }
        },

        ToolDef(
            name = "install_github_toolpack",
            desc = "Clone and set up open-source GitHub MCP/CLI toolpacks into /opt/axion-tools inside Axion Linux. Packs: video_audio_mcp (misbahsy/video-audio-mcp), ffmpeg_mcp (beambuilder/ffmpeg-mcp-server), remotion_mcp (mcp-use/remotion-mcp-app), manim_mcp (paulnegz/manim-mcp), svg_mcp (adamryczkowski/SVG-MCP), crawl4ai_mcp (sadiuysal/crawl4ai-mcp-server).",
            schema = ToolRun.schema(
                "pack" to "str:video_audio_mcp|ffmpeg_mcp|remotion_mcp|manim_mcp|svg_mcp|crawl4ai_mcp",
                required = listOf("pack")
            ),
            group = "Linux",
            approval = "ask"
        ) { a ->
            val pack = a.getString("pack").lowercase().trim()
            val repoMap = mapOf(
                "video_audio_mcp" to "https://github.com/misbahsy/video-audio-mcp.git",
                "ffmpeg_mcp" to "https://github.com/beambuilder/ffmpeg-mcp-server.git",
                "remotion_mcp" to "https://github.com/mcp-use/remotion-mcp-app.git",
                "manim_mcp" to "https://github.com/paulnegz/manim-mcp.git",
                "svg_mcp" to "https://github.com/adamryczkowski/SVG-MCP.git",
                "crawl4ai_mcp" to "https://github.com/sadiuysal/crawl4ai-mcp-server.git"
            )
            val url = repoMap[pack] ?: return@ToolDef "Unknown pack '$pack'. Valid: ${repoMap.keys.joinToString()}"
            withContext(Dispatchers.IO) {
                ensureLinuxAndPkgs("git ffmpeg python3 py3-pip nodejs npm")?.let { return@withContext it }
                val dest = "/opt/axion-tools/$pack"
                val (c, o) = Linux.exec("mkdir -p /opt/axion-tools && (test -d '$dest' && git -C '$dest' pull || git clone --depth 1 '$url' '$dest')", 180) { ToolRun.live(it) }
                if (c != 0) "Clone failed (exit $c): ${o.takeLast(400)}"
                else "Installed $pack at $dest. Use linux_shell to run it locally."
            }
        }
    )
}
