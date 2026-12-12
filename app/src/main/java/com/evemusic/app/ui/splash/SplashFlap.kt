package com.evemusic.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.evemusic.app.R
import kotlinx.coroutines.delay

// The system splash draws the 108-unit icon at 288 dp when it has no background; matching it keeps the hand-off seamless.
private val SystemSplashIconSize = 288.dp
private const val FadeOutMs = 250

/**
 * Continues the system splash: the same butterfly, in the same place, beats its wings twice and
 * then fades into the app. Drawn by the app because the system splash does not reliably animate
 * its icon on every device.
 */
@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun SplashFlap(onFinished: () -> Unit) {
    val image = AnimatedImageVector.animatedVectorResource(R.drawable.splash_butterfly)
    var flapping by remember { mutableStateOf(false) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        flapping = true
        delay(image.totalDuration.toLong())
        alpha.animateTo(0f, tween(FadeOutMs))
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha.value }
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = rememberAnimatedVectorPainter(image, flapping),
            contentDescription = null,
            modifier = Modifier.size(SystemSplashIconSize),
        )
    }
}
