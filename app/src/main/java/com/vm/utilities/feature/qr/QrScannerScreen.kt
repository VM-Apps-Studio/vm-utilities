package com.vm.utilities.feature.qr
import com.vm.utilities.core.design.VmFilledButton

import android.Manifest
import android.graphics.Rect
import android.graphics.RectF
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.vm.utilities.R
import com.vm.utilities.core.permissions.PermissionHelper
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.hypot
import kotlin.math.max

private enum class ScanBoxSize(val maxDp: Dp, val widthFraction: Float) {
    SMALL(maxDp = 200.dp, widthFraction = 0.54f),
    NORMAL(maxDp = 260.dp, widthFraction = 0.66f)
}

/**
 * Maps an ML Kit barcode [rect] from image coordinates into PreviewView (FILL_CENTER) screen coordinates.
 */
private fun mapBarcodeRectToView(
    rect: Rect,
    imageWidth: Int,
    imageHeight: Int,
    imageRotation: Int,
    viewWidth: Float,
    viewHeight: Float
): RectF {
    val rotated = imageRotation == 90 || imageRotation == 270
    val srcW = (if (rotated) imageHeight else imageWidth).toFloat()
    val srcH = (if (rotated) imageWidth else imageHeight).toFloat()
    val scale = max(viewWidth / srcW, viewHeight / srcH)
    val offsetX = (viewWidth - srcW * scale) / 2f
    val offsetY = (viewHeight - srcH * scale) / 2f
    return RectF(
        rect.left * scale + offsetX,
        rect.top * scale + offsetY,
        rect.right * scale + offsetX,
        rect.bottom * scale + offsetY
    )
}

private fun computeViewfinderRect(
    viewWidth: Float,
    viewHeight: Float,
    boxSizePx: Float,
    verticalShiftPx: Float
): RectF {
    val left = (viewWidth - boxSizePx) / 2f
    val top = (viewHeight - boxSizePx) / 2f - verticalShiftPx
    return RectF(left, top, left + boxSizePx, top + boxSizePx)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScannerScreen(
    viewModel: QrViewModel,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    var hasPermission by remember { mutableStateOf(PermissionHelper.hasCameraPermission(context)) }
    var scannedRaw by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    // User-manageable scan box size (default NORMAL; switch to SMALL for tightly packed QR tags)
    var boxMode by remember { mutableStateOf(ScanBoxSize.NORMAL) }
    val animatedMaxBoxDp by animateDpAsState(targetValue = boxMode.maxDp, label = "qr_box_dp")
    val animatedFraction by animateFloatAsState(targetValue = boxMode.widthFraction, label = "qr_box_frac")

    // Exact view dimensions so ROI filtering matches the drawn viewfinder box pixel-for-pixel
    var viewWidthPx by remember { mutableFloatStateOf(0f) }
    var viewHeightPx by remember { mutableFloatStateOf(0f) }

    // Live QR bounding box tracking for modern lock-on highlight
    var detectedViewRect by remember { mutableStateOf<RectF?>(null) }
    var pendingRaw by remember { mutableStateOf<String?>(null) }
    var focusIndicator by remember { mutableStateOf<Offset?>(null) }

    val unreadableMsg = stringResource(R.string.scanner_unreadable)
    val verticalShiftPx = with(density) { 28.dp.toPx() }
    val maxBoxPx = with(density) { animatedMaxBoxDp.toPx() }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val image = InputImage.fromFilePath(context, uri)
                BarcodeScanning.getClient().process(image)
                    .addOnSuccessListener { barcodes ->
                        val value = barcodes.firstOrNull()?.rawValue
                        if (!value.isNullOrBlank()) {
                            scannedRaw = value
                            viewModel.recordScan(value)
                        } else {
                            errorMsg = unreadableMsg
                        }
                    }
                    .addOnFailureListener { errorMsg = unreadableMsg }
            }.onFailure { errorMsg = unreadableMsg }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Brief lock-on pause so user sees the glowing box around the targeted QR before the sheet opens
    LaunchedEffect(pendingRaw) {
        val raw = pendingRaw ?: return@LaunchedEffect
        delay(220)
        scannedRaw = raw
        pendingRaw = null
        detectedViewRect = null
    }

    // Auto-hide tap-to-focus ring
    LaunchedEffect(focusIndicator) {
        if (focusIndicator != null) {
            delay(750)
            focusIndicator = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                title = { Text(stringResource(R.string.qr_scan)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (cameraRef?.cameraInfo?.hasFlashUnit() == true) {
                        IconButton(onClick = {
                            torchOn = !torchOn
                            runCatching { cameraRef?.cameraControl?.enableTorch(torchOn) }
                        }) {
                            Icon(
                                if (torchOn) Icons.Default.FlashOff else Icons.Default.FlashOn,
                                contentDescription = stringResource(R.string.scanner_torch)
                            )
                        }
                    }
                    IconButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = stringResource(R.string.scanner_from_gallery))
                    }
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Default.History, contentDescription = stringResource(R.string.scanner_history))
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .onSizeChanged { size ->
                    viewWidthPx = size.width.toFloat()
                    viewHeightPx = size.height.toFloat()
                }
                .pointerInput(cameraRef) {
                    // Pinch-to-zoom for fine / faint / distant QR codes
                    detectTransformGestures { _, _, zoom, _ ->
                        val cam = cameraRef ?: return@detectTransformGestures
                        val zs = cam.cameraInfo.zoomState.value ?: return@detectTransformGestures
                        if (zoom != 1f) {
                            val next = (zs.zoomRatio * zoom).coerceIn(zs.minZoomRatio, zs.maxZoomRatio)
                            runCatching { cam.cameraControl.setZoomRatio(next) }
                        }
                    }
                }
                .pointerInput(cameraRef, previewViewRef) {
                    // Tap-to-focus anywhere on the preview
                    detectTapGestures { offset ->
                        val cam = cameraRef ?: return@detectTapGestures
                        val pv = previewViewRef ?: return@detectTapGestures
                        focusIndicator = offset
                        runCatching {
                            val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            cam.cameraControl.startFocusAndMetering(action)
                        }
                    }
                }
        ) {
            if (!hasPermission) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.scanner_permission_denied), style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
                        VmFilledButton(onClick = { PermissionHelper.openAppDetailsSettings(context) }) {
                            Text(stringResource(R.string.open_settings))
                        }
                        FilledTonalButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Text(stringResource(R.string.scanner_from_gallery))
                        }
                    }
                }
            } else {
                val executor = remember { Executors.newSingleThreadExecutor() }
                val scanner = remember { BarcodeScanning.getClient() }
                DisposableEffect(Unit) {
                    onDispose {
                        runCatching { scanner.close() }
                        runCatching { executor.shutdown() }
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        previewViewRef = previewView
                        val future = ProcessCameraProvider.getInstance(ctx)
                        future.addListener({
                            runCatching {
                                val provider = future.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                analysis.setAnalyzer(executor) { imageProxy ->
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null && scannedRaw == null && pendingRaw == null) {
                                        val rotation = imageProxy.imageInfo.rotationDegrees
                                        val input = InputImage.fromMediaImage(mediaImage, rotation)
                                        val iw = imageProxy.width
                                        val ih = imageProxy.height
                                        scanner.process(input)
                                            .addOnSuccessListener { barcodes ->
                                                if (barcodes.isEmpty() || scannedRaw != null || pendingRaw != null) return@addOnSuccessListener
                                                val vw = viewWidthPx
                                                val vh = viewHeightPx
                                                if (vw <= 0f || vh <= 0f) return@addOnSuccessListener

                                                val boxPx = (minOf(vw, vh) * animatedFraction).coerceAtMost(maxBoxPx)
                                                val roi = computeViewfinderRect(vw, vh, boxPx, verticalShiftPx)
                                                val roiCx = roi.centerX()
                                                val roiCy = roi.centerY()

                                                // STRICT ROI FILTERING: accept ONLY barcodes whose center is inside the viewfinder box,
                                                // and when multiple are inside, pick the one closest to the exact center!
                                                val best = barcodes
                                                    .mapNotNull { b ->
                                                        val raw = b.rawValue?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                                                        val rect = b.boundingBox ?: return@mapNotNull null
                                                        val mapped = mapBarcodeRectToView(rect, iw, ih, rotation, vw, vh)
                                                        if (!roi.contains(mapped.centerX(), mapped.centerY())) return@mapNotNull null
                                                        val dist = hypot((mapped.centerX() - roiCx).toDouble(), (mapped.centerY() - roiCy).toDouble())
                                                        Triple(raw, mapped, dist)
                                                    }
                                                    .minByOrNull { it.third }

                                                if (best != null && scannedRaw == null && pendingRaw == null) {
                                                    detectedViewRect = best.second
                                                    pendingRaw = best.first
                                                    viewModel.recordScan(best.first)
                                                    runCatching {
                                                        val vib = ctx.getSystemService(Vibrator::class.java)
                                                        vib?.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
                                                    }
                                                }
                                            }
                                            .addOnCompleteListener { imageProxy.close() }
                                    } else {
                                        imageProxy.close()
                                    }
                                }
                                provider.unbindAll()
                                cameraRef = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            }.onFailure {
                                errorMsg = unreadableMsg
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Modern viewfinder overlay matching the exact ROI rect used for barcode filtering
                QrViewfinderOverlay(
                    accentColor = MaterialTheme.colorScheme.primary,
                    boxFraction = animatedFraction,
                    maxBoxDp = animatedMaxBoxDp,
                    detectedViewRect = detectedViewRect,
                    focusPoint = focusIndicator,
                    isScanning = scannedRaw == null && pendingRaw == null
                )

                // Bottom controls: Small / Normal scan box toggle + floating hint pill
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.58f)
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ScanBoxToggleChip(
                                label = stringResource(R.string.scanner_box_small),
                                selected = boxMode == ScanBoxSize.SMALL,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { boxMode = ScanBoxSize.SMALL }
                            )
                            ScanBoxToggleChip(
                                label = stringResource(R.string.scanner_box_normal),
                                selected = boxMode == ScanBoxSize.NORMAL,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { boxMode = ScanBoxSize.NORMAL }
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.62f)
                    ) {
                        Text(
                            text = errorMsg ?: stringResource(R.string.scanner_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    scannedRaw?.let { raw ->
        val walletList by viewModel.walletItems.collectAsState()
        QrResultSheet(
            raw = raw,
            existingItems = walletList,
            onDismiss = {
                scannedRaw = null
                detectedViewRect = null
                pendingRaw = null
            },
            onSaveWallet = { title, type, payload, note -> viewModel.saveToWallet(title, type, payload, note) }
        )
    }
}

@Composable
private fun ScanBoxToggleChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(if (selected) accentColor else Color.Transparent, label = "box_chip_bg")
    val fg by animateColorAsState(if (selected) Color.Black else Color.White, label = "box_chip_fg")
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun QrViewfinderOverlay(
    accentColor: Color,
    boxFraction: Float,
    maxBoxDp: Dp,
    detectedViewRect: RectF?,
    focusPoint: Offset?,
    isScanning: Boolean
) {
    val transition = rememberInfiniteTransition(label = "qr_laser")
    val laserProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "qr_laser_pos"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val boxSize = (minOf(size.width, size.height) * boxFraction).coerceAtMost(maxBoxDp.toPx())
        val left = (size.width - boxSize) / 2f
        val top = (size.height - boxSize) / 2f - 28.dp.toPx()
        val cornerRadius = 24.dp.toPx()

        // 1. Translucent dark scrim outside the scan window
        drawRect(color = Color.Black.copy(alpha = 0.60f))

        // 2. Clear rounded scan window
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        // 3. Subtle inner border for clarity
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(left, top),
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // 4. Crisp L-shaped accent corner brackets
        val bracketLen = 28.dp.toPx()
        val strokeW = 4.dp.toPx()
        val r = 6.dp.toPx()

        drawLine(accentColor, Offset(left, top + r), Offset(left, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + r, top), Offset(left + bracketLen, top), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxSize - bracketLen, top), Offset(left + boxSize - r, top), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxSize, top + r), Offset(left + boxSize, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left, top + boxSize - bracketLen), Offset(left, top + boxSize - r), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + r, top + boxSize), Offset(left + bracketLen, top + boxSize), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxSize - bracketLen, top + boxSize), Offset(left + boxSize - r, top + boxSize), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxSize, top + boxSize - bracketLen), Offset(left + boxSize, top + boxSize - r), strokeW, StrokeCap.Round)

        // 5. Animated scanning laser line inside the scan window
        if (isScanning && detectedViewRect == null) {
            val pad = 16.dp.toPx()
            val y = top + pad + (boxSize - pad * 2f) * laserProgress
            drawLine(
                color = accentColor.copy(alpha = 0.85f),
                start = Offset(left + pad, y),
                end = Offset(left + boxSize - pad, y),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 6. Tap-to-focus ring feedback
        if (focusPoint != null) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = 26.dp.toPx(),
                center = focusPoint,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // 7. Live detected QR bounding box highlight
        if (detectedViewRect != null) {
            drawRoundRect(
                color = accentColor.copy(alpha = 0.20f),
                topLeft = Offset(detectedViewRect.left, detectedViewRect.top),
                size = Size(detectedViewRect.width(), detectedViewRect.height()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(detectedViewRect.left, detectedViewRect.top),
                size = Size(detectedViewRect.width(), detectedViewRect.height()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }
    }
}
