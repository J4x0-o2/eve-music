package com.evemusic.app.analysis.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evemusic.app.R
import com.evemusic.app.analysis.domain.AnalysisStatus
import com.evemusic.app.analysis.domain.libraryRingProgress
import com.evemusic.app.ui.theme.EveColors

private val Track = Color(0xFF3A3A40)

/** A thin ring that fills as the song is analyzed. Draws an empty track while the song waits. */
@Composable
fun AnalysisRing(progress: Float, size: Dp, modifier: Modifier = Modifier, strokeWidth: Dp = 2.dp) {
    val animated by animateFloatAsState(progress, animationSpec = tween(250), label = "analysis-progress")
    val description = if (progress <= 0f) {
        stringResource(R.string.analysis_pending)
    } else {
        stringResource(R.string.analysis_progress, (progress * 100).toInt())
    }
    Canvas(modifier = modifier.size(size).semantics { contentDescription = description }) {
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(Track, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
        if (animated > 0f) {
            drawArc(
                color = EveColors.TextPrimary,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}

/** Library row ring: shown while the song waits or is being analyzed, gone once it is ready. */
@Composable
fun LibraryAnalysisRing(status: AnalysisStatus?, modifier: Modifier = Modifier) {
    val progress = libraryRingProgress(status) ?: return
    AnalysisRing(progress = progress, size = 16.dp, modifier = modifier)
}

/** Now Playing ring: fills while the playing song is analyzed, completes, then fades away. */
@Composable
fun NowPlayingAnalysisRing(status: AnalysisStatus?, modifier: Modifier = Modifier) {
    val inProgress = status is AnalysisStatus.Pending || status is AnalysisStatus.Analyzing
    AnimatedVisibility(
        visible = inProgress,
        modifier = modifier,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(durationMillis = 500, delayMillis = 450)),
    ) {
        AnalysisRing(progress = libraryRingProgress(status) ?: 1f, size = 22.dp, strokeWidth = 2.5.dp)
    }
}
