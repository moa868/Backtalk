package off.kys.backtalk.presentation.screen.preview

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.delay
import off.kys.backtalk.R
import off.kys.backtalk.util.VideoMediaHelper
import java.io.File

/**
 * Fullscreen video player screen using Android's native [VideoView] with Material 3 overlay
 * controls (play/pause, seek bar, elapsed/total duration).
 */
data class VideoPreviewScreen(
    val videoPath: String
) : Screen {

    override val key: String = "video_preview_$videoPath"

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
        var isPlaying by remember { mutableStateOf(false) }
        var isPrepared by remember { mutableStateOf(false) }
        var hasError by remember { mutableStateOf(false) }
        var showControls by remember { mutableStateOf(true) }
        var durationMs by remember { mutableIntStateOf(0) }
        var positionMs by remember { mutableIntStateOf(0) }
        var isSeeking by remember { mutableStateOf(false) }

        val videoUri = remember(videoPath) {
            if (videoPath.startsWith("content://") || videoPath.startsWith("file://")) {
                Uri.parse(videoPath)
            } else {
                Uri.fromFile(File(videoPath))
            }
        }

        LaunchedEffect(isPlaying, isPrepared, isSeeking) {
            while (isPlaying && isPrepared) {
                if (!isSeeking) {
                    positionMs = videoViewRef?.currentPosition ?: positionMs
                }
                delay(200L)
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                videoViewRef?.stopPlayback()
                videoViewRef = null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    showControls = !showControls
                }
        ) {
            if (hasError) {
                Text(
                    text = stringResource(R.string.video_preview_error),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(videoUri)
                            setOnPreparedListener { mp ->
                                isPrepared = true
                                durationMs = mp.duration.coerceAtLeast(0)
                                mp.isLooping = false
                                start()
                                isPlaying = true
                            }
                            setOnCompletionListener {
                                isPlaying = false
                                positionMs = durationMs
                                showControls = true
                            }
                            setOnErrorListener { _, _, _ ->
                                hasError = true
                                isPlaying = false
                                true
                            }
                            videoViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                )
            }

            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = { navigator.pop() },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.45f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.round_arrow_back_24),
                                contentDescription = stringResource(R.string.common_back)
                            )
                        }
                    }

                    // Center play/pause button
                    if (!hasError) {
                        Surface(
                            onClick = {
                                val vv = videoViewRef ?: return@Surface
                                if (isPlaying) {
                                    vv.pause()
                                    isPlaying = false
                                } else {
                                    if (durationMs > 0 && positionMs >= durationMs) {
                                        vv.seekTo(0)
                                        positionMs = 0
                                    }
                                    vv.start()
                                    isPlaying = true
                                }
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(
                                        if (isPlaying) R.drawable.round_pause_24
                                        else R.drawable.round_play_arrow_24
                                    ),
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.video_preview_pause
                                        else R.string.video_preview_play
                                    ),
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    // Bottom seek bar
                    if (!hasError && durationMs > 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .align(Alignment.BottomCenter)
                        ) {
                            Slider(
                                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                                onValueChange = { newPos ->
                                    isSeeking = true
                                    positionMs = newPos.toInt()
                                },
                                onValueChangeFinished = {
                                    videoViewRef?.seekTo(positionMs)
                                    isSeeking = false
                                },
                                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = VideoMediaHelper.formatDuration(positionMs.toLong()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = VideoMediaHelper.formatDuration(durationMs.toLong()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
