package com.vm.utilities.feature.qr

import android.Manifest
import android.graphics.Rect
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScannerScreen(
    viewModel: QrViewModel,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(PermissionHelper.hasCameraPermission(context)) }
    var scannedRaw by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    // Live QR bounding box tracking for modern lock-on highlight
    var detectedRect by remember { mutableStateOf<Rect?>(null) }
    var imageWidth by remember { mutableIntStateOf(0) }
    var imageHeight by remember { mutableIntStateOf(0) }
    var imageRotation by remember { mutableIntStateOf(0) }
    var pendingRaw by remember { mutableStateOf<String?>(null) }

    val unreadableMsg = stringResource(R.string.scanner_unreadable)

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

    // Brief lock-on pause so user sees the glowing box around the detected QR before the sheet opens
    LaunchedEffect(pendingRaw) {
        val raw = pendingRaw ?: return@LaunchedEffect
        delay(220)
        scannedRaw = raw
        pendingRaw = null
        detectedRect = null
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
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!hasPermission) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.scanner_permission_denied), style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
                        Button(onClick = { PermissionHelper.openAppDetailsSettings(context) }) {
                            Text(stringResource(R.string.open_settings))
                        }
                        Button(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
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
                                                val barcode = barcodes.firstOrNull()
                                                val value = barcode?.rawValue
                                                if (!value.isNullOrBlank() && scannedRaw == null && pendingRaw == null) {
                                                    imageWidth = iw
                                                    imageHeight = ih
                                                    imageRotation = rotation
                                                    detectedRect = barcode.boundingBox
                                                    pendingRaw = value
                                                    viewModel.recordScan(value)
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

                // Modern viewfinder overlay: darkened scrim, rounded scan window, corner brackets, animated scan line, & live QR box
                QrViewfinderOverlay(
                    accentColor = MaterialTheme.colorScheme.primary,
                    detectedRect = detectedRect,
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    imageRotation = imageRotation,
                    isScanning = scannedRaw == null && pendingRaw == null
                )

                // Clean floating pill hint below the viewfinder
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp, start = 24.dp, end = 24.dp)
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

    scannedRaw?.let { raw ->
        QrResultSheet(
            raw = raw,
            onDismiss = {
                scannedRaw = null
                detectedRect = null
                pendingRaw = null
            },
            onSaveWallet = { title, type, payload -> viewModel.saveToWallet(title, type, payload) }
        )
    }
}

@Composable
private fun QrViewfinderOverlay(
    accentColor: Color,
    detectedRect: Rect?,
    imageWidth: Int,
    imageHeight: Int,
    imageRotation: Int,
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
        val boxSize = (minOf(size.width, size.height) * 0.68f).coerceAtMost(290.dp.toPx())
        val left = (size.width - boxSize) / 2f
        val top = (size.height - boxSize) / 2f - 28.dp.toPx()
        val cornerRadius = 24.dp.toPx()

        // 1. Translucent dark scrim outside the scan window
        drawRect(color = Color.Black.copy(alpha = 0.56f))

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
        val bracketLen = 30.dp.toPx()
        val strokeW = 4.dp.toPx()
        val r = 6.dp.toPx()

        // Top-left
        drawLine(accentColor, Offset(left, top + r), Offset(left, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + r, top), Offset(left + bracketLen, top), strokeW, StrokeCap.Round)
        // Top-right
        drawLine(accentColor, Offset(left + boxSize - bracketLen, top), Offset(left + boxSize - r, top), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxSize, top + r), Offset(left + boxSize, top + bracketLen), strokeW, StrokeCap.Round)
        // Bottom-left
        drawLine(accentColor, Offset(left, top + boxSize - bracketLen), Offset(left, top + boxSize - r), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + r, top + boxSize), Offset(left + bracketLen, top + boxSize), strokeW, StrokeCap.Round)
        // Bottom-right
        drawLine(accentColor, Offset(left + boxSize - bracketLen, top + boxSize), Offset(left + boxSize - r, top + boxSize), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxSize, top + boxSize - bracketLen), Offset(left + boxSize, top + boxSize - r), strokeW, StrokeCap.Round)

        // 5. Animated scanning laser line inside the scan window
        if (isScanning && detectedRect == null) {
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

        // 6. Live detected QR bounding box highlight (mapped with PreviewView FILL_CENTER math)
        if (detectedRect != null && imageWidth > 0 && imageHeight > 0) {
            val rotated = imageRotation == 90 || imageRotation == 270
            val srcW = (if (rotated) imageHeight else imageWidth).toFloat()
            val srcH = (if (rotated) imageWidth else imageHeight).toFloat()
            val scale = max(size.width / srcW, size.height / srcH)
            val offsetX = (size.width - srcW * scale) / 2f
            val offsetY = (size.height - srcH * scale) / 2f

            val mappedLeft = detectedRect.left * scale + offsetX
            val mappedTop = detectedRect.top * scale + offsetY
            val mappedW = (detectedRect.right - detectedRect.left) * scale
            val mappedH = (detectedRect.bottom - detectedRect.top) * scale

            drawRoundRect(
                color = accentColor.copy(alpha = 0.18f),
                topLeft = Offset(mappedLeft, mappedTop),
                size = Size(mappedW, mappedH),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(mappedLeft, mappedTop),
                size = Size(mappedW, mappedH),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }
    }
}
