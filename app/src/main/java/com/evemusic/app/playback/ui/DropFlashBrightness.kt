package com.evemusic.app.playback.ui

import android.app.Activity
import android.provider.Settings as SystemSettings
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import com.evemusic.app.glow.ui.GlowFrame
import kotlin.math.abs

private const val NONE = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

/** Smaller changes are skipped: each brightness change is a call to the window manager. */
private const val MIN_STEP = 0.02f

/**
 * Pushes the screen brightness toward full with the drop's flash, then hands it back to
 * the system. Only while this is composed and [enabled]; it never touches system settings.
 */
@Composable
fun DropFlashBrightness(glow: State<GlowFrame>, enabled: Boolean) {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity, enabled) {
        onDispose { activity.setBrightness(NONE) }
    }
    if (!enabled) return
    LaunchedEffect(activity) {
        val base = activity.systemBrightness()
        var applied = NONE
        snapshotFlow { glow.value.flash }.collect { flash ->
            val target = if (flash < MIN_STEP) NONE else base + (1f - base) * flash
            val switching = (target == NONE) != (applied == NONE)
            if (switching || abs(target - applied) >= MIN_STEP) {
                activity.setBrightness(target)
                applied = target
            }
        }
    }
}

private fun Activity.setBrightness(value: Float) {
    val attributes = window.attributes
    if (attributes.screenBrightness == value) return
    attributes.screenBrightness = value
    window.attributes = attributes
}

/** The user's brightness as 0..1; mid-level if the system does not say. */
private fun Activity.systemBrightness(): Float =
    SystemSettings.System.getInt(contentResolver, SystemSettings.System.SCREEN_BRIGHTNESS, 128) / 255f
