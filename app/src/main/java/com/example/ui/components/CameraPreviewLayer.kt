package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.FocusReticleState
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.ViewfinderCyan

@SuppressLint("ClickableViewAccessibility")
@Composable
fun CameraPreviewLayer(
    permissionGranted: Boolean,
    isFrontCamera: Boolean,
    isTorchEnabled: Boolean,
    zoomRatio: Float,
    exposureIndex: Int,
    ghostFrameBitmap: Bitmap?,
    ghostFrameAlpha: Float,
    ghostFrameRequestSeq: Long,
    focusReticle: FocusReticleState?,
    onCapabilitiesChanged: (available: Boolean, hasTorch: Boolean, maxZoom: Float, minEv: Int, maxEv: Int, error: String?) -> Unit,
    onZoomPinched: (Float) -> Unit,
    onGhostFrameCaptured: (Bitmap?) -> Unit,
    onFocusTap: (xPx: Float, yPx: Float) -> Unit,
    onBackgroundTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentZoom by rememberUpdatedState(zoomRatio)
    val onZoomPinchedRef by rememberUpdatedState(onZoomPinched)

    if (!permissionGranted) {
        StudioBackdrop(modifier = modifier)
        return
    }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraFailed by remember { mutableStateOf(false) }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // COMPATIBLE uses TextureView so translucent, rotated Compose/WebView overlays
            // composite seamlessly and previewView.bitmap supports Ghost Reference Frame capture.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val scaleDetector = remember(previewView) {
        ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val cam = boundCamera ?: return false
                    val max = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
                    val next = (currentZoom * detector.scaleFactor).coerceIn(1f, max)
                    onZoomPinchedRef(next)
                    return true
                }
            }
        )
    }

    DisposableEffect(isFrontCamera, lifecycleOwner) {
        var isDisposed = false
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener({
            if (isDisposed) return@addListener
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val selector = if (isFrontCamera) {
                    if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                } else {
                    if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        cameraFailed = true
                        onCapabilitiesChanged(false, false, 1f, 0, 0, "No camera hardware detected")
                        return@addListener
                    }
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                boundCamera = camera
                cameraFailed = false

                val zoomState = camera.cameraInfo.zoomState.value
                val evRange = camera.cameraInfo.exposureState.exposureCompensationRange
                val hasTorch = camera.cameraInfo.hasFlashUnit() && !isFrontCamera
                onCapabilitiesChanged(
                    true,
                    hasTorch,
                    zoomState?.maxZoomRatio ?: 4f,
                    evRange.lower,
                    evRange.upper,
                    null
                )
            }.onFailure { throwable ->
                cameraFailed = true
                onCapabilitiesChanged(false, false, 1f, 0, 0, throwable.localizedMessage)
            }
        }, executor)

        onDispose { isDisposed = true }
    }

    LaunchedEffect(boundCamera, isTorchEnabled, isFrontCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        runCatching {
            if (cam.cameraInfo.hasFlashUnit() && !isFrontCamera) {
                cam.cameraControl.enableTorch(isTorchEnabled)
            } else {
                cam.cameraControl.enableTorch(false)
            }
        }
    }

    LaunchedEffect(boundCamera, zoomRatio) {
        val cam = boundCamera ?: return@LaunchedEffect
        runCatching {
            val max = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
            cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(1f, max))
        }
    }

    LaunchedEffect(boundCamera, exposureIndex) {
        val cam = boundCamera ?: return@LaunchedEffect
        runCatching {
            val range = cam.cameraInfo.exposureState.exposureCompensationRange
            if (cam.cameraInfo.exposureState.isExposureCompensationSupported) {
                cam.cameraControl.setExposureCompensationIndex(exposureIndex.coerceIn(range.lower, range.upper))
            }
        }
    }

    LaunchedEffect(ghostFrameRequestSeq) {
        if (ghostFrameRequestSeq > 0L) {
            val bmp = runCatching { previewView.bitmap }.getOrNull()
            onGhostFrameCaptured(bmp)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(StudioObsidian)) {
        if (cameraFailed) {
            StudioBackdrop(modifier = Modifier.fillMaxSize())
        } else {
            AndroidView(
                factory = { previewView },
                update = { view ->
                    view.setOnTouchListener { v, event ->
                        scaleDetector.onTouchEvent(event)
                        if (event.action == MotionEvent.ACTION_UP && !scaleDetector.isInProgress) {
                            onBackgroundTap()
                            onFocusTap(event.x, event.y)
                            val factory = view.meteringPointFactory
                            val point = factory.createPoint(event.x, event.y)
                            val action = FocusMeteringAction.Builder(point).build()
                            runCatching { boundCamera?.cameraControl?.startFocusAndMetering(action) }
                            v.performClick()
                        }
                        true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Semi-transparent Ghost / Onion Skin Freeze Frame overlay
        if (ghostFrameBitmap != null) {
            Image(
                bitmap = ghostFrameBitmap.asImageBitmap(),
                contentDescription = "Camera ghost reference frame",
                contentScale = ContentScale.Crop,
                alpha = ghostFrameAlpha,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Animated tap-to-focus reticle
        if (focusReticle != null) {
            FocusReticleAnimation(reticle = focusReticle)
        }
    }
}

@Composable
private fun FocusReticleAnimation(reticle: FocusReticleState) {
    val scale = remember(reticle.triggerId) { Animatable(1.45f) }
    val alpha = remember(reticle.triggerId) { Animatable(1f) }

    LaunchedEffect(reticle.triggerId) {
        scale.animateTo(1f, animationSpec = tween(220))
        alpha.animateTo(0f, animationSpec = tween(650))
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = 26.dp.toPx() * scale.value
        val color = ViewfinderCyan.copy(alpha = alpha.value)
        val center = Offset(reticle.xPx, reticle.yPx)
        drawCircle(color = color, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = color, radius = 3.dp.toPx(), center = center)
    }
}

@Composable
fun StudioBackdrop(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(StudioObsidian)) {
        Image(
            painter = painterResource(id = R.drawable.img_camera_studio),
            contentDescription = "CamLayer studio backdrop",
            contentScale = ContentScale.Crop,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x990D0F12),
                            Color(0x440D0F12),
                            Color(0xCC0D0F12)
                        )
                    )
                )
        )
    }
}
