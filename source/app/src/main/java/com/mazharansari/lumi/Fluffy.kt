package com.mazharansari.lumi

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import kotlin.math.sin

/** 2.4: one fluffy, furry version of each ORIGINAL bot avatar (same shape, colour and eyes), in BotShapes order. */
val FLUFFY24 = listOf(
    R.drawable.fz_00, R.drawable.fz_01, R.drawable.fz_02, R.drawable.fz_03, R.drawable.fz_04, R.drawable.fz_05,
    R.drawable.fz_06, R.drawable.fz_07, R.drawable.fz_08, R.drawable.fz_09, R.drawable.fz_10, R.drawable.fz_11,
    R.drawable.fz_12, R.drawable.fz_13, R.drawable.fz_14, R.drawable.fz_15, R.drawable.fz_16, R.drawable.fz_17,
)

/**
 * Code-driven motion on the still image.
 * Idle: slow breathing scale, gentle sway, and a blink on the main bot (a quick vertical squint).
 * Working (thinking, streaming, running tools): a hopping bounce with squash on landing, a head tilt and a wiggle.
 */
@Composable
fun FluffyAvatar(i: Int, size: Dp, working: Boolean = false, modifier: Modifier = Modifier) {
    val idx = i.mod(FLUFFY24.size)
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { val t0 = withFrameMillis { it }; while (true) { withFrameMillis { t = (it - t0) / 1000f } } }
    val w by animateFloatAsState(if (working) 1f else 0f, tween(350), label = "w")
    var blink by remember { mutableFloatStateOf(0f) }
    if (idx == MAIN_BOT) LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay((2600..5200).random().toLong())
        animate(0f, 1f, animationSpec = tween(80)) { v, _ -> blink = v }; kotlinx.coroutines.delay(60); animate(1f, 0f, animationSpec = tween(120)) { v, _ -> blink = v } } }
    Box(modifier.size(size).graphicsLayer {
        // idle
        val breath = 1f + 0.025f * sin(t * 1.6f)
        val sway = 2.2f * sin(t * 0.9f)
        // working: hop every ~0.7 s, tilt, wiggle
        val ph = (t / 0.7f) % 1f
        val hop = abs(sin(ph * Math.PI.toFloat()))
        val land = 1f - hop
        val hopY = -hop * size.toPx() * 0.16f
        val sq = 1f - 0.08f * land * land
        val tilt = 9f * sin(t * 4.2f)
        val wig = 5f * sin(t * 11f)
        scaleX = breath * (1f - w) + (1f + (1f - sq) * 0.8f) * w
        scaleY = breath * (1f - w) + sq * w
        scaleY *= 1f - 0.10f * blink * (1f - w)
        translationY = hopY * w
        rotationZ = sway * (1f - w) + (tilt + wig) * w
        transformOrigin = TransformOrigin(0.5f, if (w > 0.5f) 0.9f else 0.85f)
    }) {
        Image(painterResource(FLUFFY24[idx]), null, Modifier.size(size), contentScale = ContentScale.Fit)
    }
}
