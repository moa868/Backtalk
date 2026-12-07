package off.kys.backtalk.presentation.screen.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.view.MotionEvent
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import off.kys.backtalk.R
import off.kys.backtalk.util.VideoMediaHelper
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private enum class CaptureMode {
    PHOTO,
    VIDEO
}

private data class CapturedMedia(
    val uri: Uri,
    val mimeType: String,
    val isVideo: Boolean
)

class CameraCaptureScreen(
    private val onMediaCaptured: (uri: Uri, mimeType: String, caption: String?) -> Unit
) : Screen {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        var captureMode by remember { mutableStateOf(CaptureMode.PHOTO) }
        var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
        var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
        var capturedMedia by remember { mutableStateOf<CapturedMedia?>(null) }
        var captionText by remember { mutableStateOf("") }
        var isCapturing by remember { mutableStateOf(false) }

        var activeRecording by remember { mutableStateOf<Recording?>(null) }
        var isRecordingVideo by remember { mutableStateOf(false) }
        var recordingDurationMs by remember { mutableLongStateOf(0L) }

        val imageCapture = remember { ImageCapture.Builder().build() }
        val videoCapture = remember {
            val recorder = Recorder.Builder()
                .setQualitySelector(
                    QualitySelector.from(
                        Quality.HD,
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                )
                .build()
            VideoCapture.withOutput(recorder)
        }

        LaunchedEffect(flashMode) {
            imageCapture.flashMode = flashMode
        }

        LaunchedEffect(isRecordingVideo) {
            if (isRecordingVideo) {
                recordingDurationMs = 0L
                val startTime = System.currentTimeMillis()
                while (isRecordingVideo) {
                    delay(250L)
                    recordingDurationMs = System.currentTimeMillis() - startTime
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                try {
                    activeRecording?.stop()
                } catch (_: Exception) {
                    // Ignore stop error on dispose
                }
                activeRecording = null
            }
        }

        fun beginVideoRecording(withAudio: Boolean) {
            val videoFile = File(context.cacheDir, "video_${System.currentTimeMillis()}.mp4")
            val outputOptions = FileOutputOptions.Builder(videoFile).build()
            var pending = videoCapture.output.prepareRecording(context, outputOptions)
            if (withAudio && ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                @SuppressLint("MissingPermission")
                pending = pending.withAudioEnabled()
            }
            activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> {
                        isRecordingVideo = true
                    }

                    is VideoRecordEvent.Finalize -> {
                        isRecordingVideo = false
                        activeRecording = null
                        if (!event.hasError() && videoFile.exists() && videoFile.length() > 0L) {
                            capturedMedia = CapturedMedia(
                                uri = Uri.fromFile(videoFile),
                                mimeType = "video/mp4",
                                isVideo = true
                            )
                        } else {
                            videoFile.delete()
                        }
                    }
                }
            }
        }

        val audioPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            beginVideoRecording(withAudio = granted)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Crossfade(
                targetState = capturedMedia != null,
                label = "CameraStateTransition"
            ) { isReviewing ->
                if (!isReviewing) {
                    ActiveCameraView(
                        captureMode = captureMode,
                        lensFacing = lensFacing,
                        flashMode = flashMode,
                        imageCapture = imageCapture,
                        videoCapture = videoCapture,
                        isCapturing = isCapturing,
                        isRecordingVideo = isRecordingVideo,
                        recordingDurationMs = recordingDurationMs,
                        onModeChange = { mode ->
                            if (!isRecordingVideo && !isCapturing) {
                                captureMode = mode
                            }
                        },
                        onClose = {
                            if (isRecordingVideo) {
                                activeRecording?.stop()
                                activeRecording = null
                                isRecordingVideo = false
                            }
                            navigator.pop()
                        },
                        onFlashToggle = {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                                else -> ImageCapture.FLASH_MODE_OFF
                            }
                        },
                        onSwitchCamera = {
                            if (!isRecordingVideo) {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                    CameraSelector.LENS_FACING_FRONT
                                } else {
                                    CameraSelector.LENS_FACING_BACK
                                }
                            }
                        },
                        onShutterClick = {
                            when (captureMode) {
                                CaptureMode.PHOTO -> {
                                    isCapturing = true
                                    captureImage(context, imageCapture) { uri ->
                                        isCapturing = false
                                        if (uri != null) {
                                            capturedMedia = CapturedMedia(
                                                uri = uri,
                                                mimeType = "image/jpeg",
                                                isVideo = false
                                            )
                                        }
                                    }
                                }

                                CaptureMode.VIDEO -> {
                                    if (isRecordingVideo) {
                                        activeRecording?.stop()
                                    } else {
                                        val hasAudio = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasAudio) {
                                            beginVideoRecording(withAudio = true)
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                            }
                        }
                    )
                } else {
                    val media = capturedMedia
                    MediaReviewView(
                        media = media,
                        captionText = captionText,
                        onCaptionChange = { captionText = it },
                        onRetake = {
                            media?.uri?.path?.let { File(it).delete() }
                            capturedMedia = null
                            captionText = ""
                        },
                        onAccept = {
                            media?.let {
                                onMediaCaptured(
                                    it.uri,
                                    it.mimeType,
                                    captionText.ifBlank { null }
                                )
                                navigator.pop()
                            }
                        }
                    )
                }
            }
        }
    }

    @Composable
    private fun ActiveCameraView(
        captureMode: CaptureMode,
        lensFacing: Int,
        flashMode: Int,
        imageCapture: ImageCapture,
        videoCapture: VideoCapture<Recorder>,
        isCapturing: Boolean,
        isRecordingVideo: Boolean,
        recordingDurationMs: Long,
        onModeChange: (CaptureMode) -> Unit,
        onClose: () -> Unit,
        onFlashToggle: () -> Unit,
        onSwitchCamera: () -> Unit,
        onShutterClick: () -> Unit
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                lensFacing = lensFacing,
                captureMode = captureMode,
                imageCapture = imageCapture,
                videoCapture = videoCapture
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 32.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = onClose,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.4f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.round_close_24),
                        contentDescription = stringResource(R.string.common_close)
                    )
                }

                if (isRecordingVideo) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = VideoMediaHelper.formatDuration(recordingDurationMs),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }

                if (captureMode == CaptureMode.PHOTO) {
                    FilledIconButton(
                        onClick = onFlashToggle,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.4f),
                            contentColor = if (flashMode == ImageCapture.FLASH_MODE_OFF) Color.White else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        val icon = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> R.drawable.round_flash_on_24
                            ImageCapture.FLASH_MODE_AUTO -> R.drawable.round_flash_auto_24
                            else -> R.drawable.round_flash_off_24
                        }
                        Icon(
                            painter = painterResource(icon),
                            contentDescription = stringResource(R.string.camera_flash)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (!isRecordingVideo) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ModeChip(
                                label = stringResource(R.string.camera_mode_photo),
                                selected = captureMode == CaptureMode.PHOTO,
                                onClick = { onModeChange(CaptureMode.PHOTO) }
                            )
                            ModeChip(
                                label = stringResource(R.string.camera_mode_video),
                                selected = captureMode == CaptureMode.VIDEO,
                                onClick = { onModeChange(CaptureMode.VIDEO) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(56.dp))

                    val shutterScale by animateFloatAsState(
                        targetValue = if (isCapturing) 0.8f else 1f,
                        label = "ShutterScale"
                    )
                    val innerSize by animateDpAsState(
                        targetValue = if (isRecordingVideo) 32.dp else 64.dp,
                        label = "ShutterInnerSize"
                    )
                    val innerCorner by animateDpAsState(
                        targetValue = if (isRecordingVideo) 8.dp else 32.dp,
                        label = "ShutterInnerCorner"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(80.dp)
                            .scale(shutterScale)
                            .clip(CircleShape)
                            .background(Color.Transparent)
                            .border(4.dp, Color.White, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !isCapturing,
                                onClick = onShutterClick
                            )
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(innerSize),
                                shape = RoundedCornerShape(innerCorner),
                                color = if (captureMode == CaptureMode.VIDEO) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    Color.White
                                }
                            ) {}
                        }
                    }

                    if (!isRecordingVideo) {
                        FilledIconButton(
                            onClick = onSwitchCamera,
                            modifier = Modifier.size(56.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.4f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.round_autorenew_24),
                                contentDescription = stringResource(R.string.camera_switch),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    } else {
                        Box(modifier = Modifier.size(56.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun ModeChip(
        label: String,
        selected: Boolean,
        onClick: () -> Unit
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = if (selected) Color.White else Color.Transparent,
            contentColor = if (selected) Color.Black else Color.White
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }

    @Composable
    private fun MediaReviewView(
        media: CapturedMedia?,
        captionText: String,
        onCaptionChange: (String) -> Unit,
        onRetake: () -> Unit,
        onAccept: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (media?.isVideo == true) {
                var isPlaying by remember { mutableStateOf(true) }
                var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(media.uri)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                                isPlaying = true
                            }
                            videoViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            val vv = videoViewRef ?: return@clickable
                            if (vv.isPlaying) {
                                vv.pause()
                                isPlaying = false
                            } else {
                                vv.start()
                                isPlaying = true
                            }
                        }
                )

                if (!isPlaying) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.round_play_arrow_24),
                                contentDescription = stringResource(R.string.video_preview_play),
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            } else {
                AsyncImage(
                    model = media?.uri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize(0.42f)
                    .align(Alignment.BottomCenter)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.8f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onRetake,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.camera_retake),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.round_check_24),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = stringResource(R.string.camera_send),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Matches MediaPickerSheet's caption TextField styling identically
                TextField(
                    value = captionText,
                    onValueChange = onCaptionChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    textStyle = TextStyle(textDirection = TextDirection.Content),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3
                )
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Composable
    private fun CameraPreview(
        modifier: Modifier,
        lensFacing: Int,
        captureMode: CaptureMode,
        imageCapture: ImageCapture,
        videoCapture: VideoCapture<Recorder>
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val preview = remember { Preview.Builder().build() }
        val previewView = remember { PreviewView(context) }

        val cameraSelector = remember(lensFacing) {
            CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()
        }

        LaunchedEffect(lensFacing, captureMode) {
            val cameraProvider = context.getCameraProvider()
            cameraProvider.unbindAll()
            val camera = when (captureMode) {
                CaptureMode.PHOTO -> cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )

                CaptureMode.VIDEO -> cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    videoCapture
                )
            }
            preview.surfaceProvider = previewView.surfaceProvider

            previewView.setOnTouchListener { view, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    view.performClick()
                    val factory = previewView.meteringPointFactory
                    val point = factory.createPoint(event.x, event.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    camera.cameraControl.startFocusAndMetering(action)
                    true
                } else {
                    false
                }
            }
        }

        AndroidView(factory = { previewView }, modifier = modifier)
    }

    private fun captureImage(
        context: Context,
        imageCapture: ImageCapture,
        onResult: (Uri?) -> Unit
    ) {
        val outputDirectory = context.cacheDir
        val photoFile = File(outputDirectory, "${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    onResult(Uri.fromFile(photoFile))
                }

                override fun onError(exception: ImageCaptureException) {
                    exception.printStackTrace()
                    onResult(null)
                }
            }
        )
    }

    private suspend fun Context.getCameraProvider(): ProcessCameraProvider =
        suspendCancellableCoroutine { continuation ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

            cameraProviderFuture.addListener({
                try {
                    @Suppress("BlockingMethodInNonBlockingContext")
                    val cameraProvider = cameraProviderFuture.get()
                    continuation.resume(cameraProvider)
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            }, ContextCompat.getMainExecutor(this))

            continuation.invokeOnCancellation {
                cameraProviderFuture.cancel(true)
            }
        }
}
