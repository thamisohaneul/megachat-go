package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.PeepEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.nio.ByteBuffer
import java.util.EnumMap
import java.util.concurrent.Executors

/**
 * Generates genuine scannable 2D boolean QR Matrix using ZXing with Level H (30% error correction).
 * This ensures the QR code is fully readable by any camera lens even with a center avatar.
 */
object ProfileQrCodeHelper {

    fun generateValidQrMatrix(content: String, targetGridSize: Int = 29): QrMatrixData {
        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.MARGIN, 1)
            }
            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                targetGridSize,
                targetGridSize,
                hints
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val grid = Array(height) { r ->
                BooleanArray(width) { c ->
                    bitMatrix.get(c, r)
                }
            }
            QrMatrixData(grid = grid, size = width)
        } catch (e: Exception) {
            Log.e("ProfileQrCodeHelper", "Error generating QR code", e)
            // Fallback deterministic standard 25x25 matrix
            generateFallbackMatrix()
        }
    }

    private fun generateFallbackMatrix(): QrMatrixData {
        val size = 25
        val grid = Array(size) { BooleanArray(size) }
        // Simple fallback
        for (r in 0 until size) {
            for (c in 0 until size) {
                if ((r < 7 && c < 7) || (r < 7 && c >= size - 7) || (r >= size - 7 && c < 7)) {
                    grid[r][c] = true
                } else {
                    grid[r][c] = (r + c) % 2 == 0
                }
            }
        }
        return QrMatrixData(grid = grid, size = size)
    }

    fun parseScannedProfileUsername(rawText: String): String {
        val clean = rawText.trim()
        return when {
            clean.contains("/@") -> clean.substringAfterLast("/@").substringBefore("?").substringBefore("/")
            clean.contains("/user/") -> clean.substringAfterLast("/user/").substringBefore("?").substringBefore("/")
            clean.contains("megachat.app/") -> clean.substringAfterLast("megachat.app/").removePrefix("@").substringBefore("?").substringBefore("/")
            clean.startsWith("@") -> clean.removePrefix("@")
            clean.startsWith("megachat://") -> clean.removePrefix("megachat://").removePrefix("@")
            else -> clean.substringAfterLast("/").removePrefix("@")
        }.trim().lowercase()
    }
}

data class QrMatrixData(
    val grid: Array<BooleanArray>,
    val size: Int
)

/**
 * Modern aesthetic QR Canvas rendering authentic modules from genuine ZXing matrix
 * with smooth squircle styling and central avatar cutout.
 */
@Composable
fun GenuineProfileQrCanvas(
    qrContent: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    cutoutRadiusRatio: Float = 0.22f
) {
    val qrData = remember(qrContent) {
        ProfileQrCodeHelper.generateValidQrMatrix(qrContent)
    }

    Canvas(modifier = modifier) {
        val gridSize = qrData.size
        val moduleSize = size.width / gridSize
        val grid = qrData.grid

        // Clear background
        drawRect(color = Color.White)

        val centerIndex = gridSize / 2
        val cutoutModules = (gridSize * cutoutRadiusRatio).toInt()

        fun isCenterCutout(r: Int, c: Int): Boolean {
            val distR = kotlin.math.abs(r - centerIndex)
            val distC = kotlin.math.abs(c - centerIndex)
            return distR <= cutoutModules && distC <= cutoutModules
        }

        fun isFinderPattern(r: Int, c: Int): Boolean {
            if (r < 7 && c < 7) return true
            if (r < 7 && c >= gridSize - 7) return true
            if (r >= gridSize - 7 && c < 7) return true
            return false
        }

        // Draw regular data modules as rounded squircles
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (isFinderPattern(r, c) || isCenterCutout(r, c)) continue
                if (grid[r][c]) {
                    drawRoundRect(
                        color = dotColor,
                        topLeft = Offset(c * moduleSize + moduleSize * 0.08f, r * moduleSize + moduleSize * 0.08f),
                        size = Size(moduleSize * 0.84f, moduleSize * 0.84f),
                        cornerRadius = CornerRadius(moduleSize * 0.38f)
                    )
                }
            }
        }

        // Helper to draw smooth authentic eye finder patterns
        fun drawFinder(startR: Int, startC: Int) {
            val x = startC * moduleSize
            val y = startR * moduleSize
            val finderPixelSize = 7 * moduleSize

            // Outer rounded square
            drawRoundRect(
                color = dotColor,
                topLeft = Offset(x, y),
                size = Size(finderPixelSize, finderPixelSize),
                cornerRadius = CornerRadius(moduleSize * 1.8f)
            )
            // White inner cutout
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x + moduleSize, y + moduleSize),
                size = Size(finderPixelSize - 2 * moduleSize, finderPixelSize - 2 * moduleSize),
                cornerRadius = CornerRadius(moduleSize * 1.2f)
            )
            // Inner eye core
            drawRoundRect(
                color = dotColor,
                topLeft = Offset(x + 2 * moduleSize, y + 2 * moduleSize),
                size = Size(finderPixelSize - 4 * moduleSize, finderPixelSize - 4 * moduleSize),
                cornerRadius = CornerRadius(moduleSize * 0.9f)
            )
        }

        // Draw 3 primary corner finders
        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)
    }
}

/**
 * In-App Camera QR Scanner dialog that scans other users' profile QR codes with the camera,
 * decodes the username/link, and immediately opens the user's profile on screen!
 */
@Composable
fun ProfileQrCameraScannerDialog(
    availablePeeps: List<PeepEntity> = emptyList(),
    onDismiss: () -> Unit,
    onScannedUser: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    var manualQuery by remember { mutableStateOf("") }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var cameraControlRef by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }
    var scannedResultText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("profile_camera_scanner_dialog")
        ) {
            if (hasCameraPermission) {
                // CameraX Viewfinder
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        val executor = Executors.newSingleThreadExecutor()

                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            val multiFormatReader = MultiFormatReader().apply {
                                val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
                                    put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
                                }
                                setHints(hints)
                            }

                            imageAnalysis.setAnalyzer(executor) { imageProxy ->
                                if (scannedResultText != null) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                try {
                                    val planes = imageProxy.planes
                                    val buffer: ByteBuffer = planes[0].buffer
                                    val data = ByteArray(buffer.remaining())
                                    buffer.get(data)
                                    val width = imageProxy.width
                                    val height = imageProxy.height

                                    val source = PlanarYUVLuminanceSource(
                                        data, width, height, 0, 0, width, height, false
                                    )
                                    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))

                                    val result = multiFormatReader.decodeWithState(binaryBitmap)
                                    val decodedText = result.text
                                    if (!decodedText.isNullOrBlank()) {
                                        scannedResultText = decodedText
                                        val username = ProfileQrCodeHelper.parseScannedProfileUsername(decodedText)
                                        ContextCompat.getMainExecutor(ctx).execute {
                                            onScannedUser(username)
                                        }
                                    }
                                } catch (_: Exception) {
                                    // Normal while scanning frames with no QR in sight
                                } finally {
                                    multiFormatReader.reset()
                                    imageProxy.close()
                                }
                            }

                            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                            try {
                                cameraProvider.unbindAll()
                                val camera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    cameraSelector,
                                    preview,
                                    imageAnalysis
                                )
                                cameraControlRef = camera.cameraControl
                            } catch (exc: Exception) {
                                Log.e("ProfileQrScanner", "Use case binding failed", exc)
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    }
                )
            } else {
                // Permission rationale box
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Camera Access Required",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Allow camera access to instantly scan other users' profile QR codes, or choose a peep from the list below.",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9333EA))
                    ) {
                        Text("Enable Camera", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Scanner overlay cutout and animated scan line
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.ime)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 44.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .testTag("close_camera_scanner_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }

                    Text(
                        text = "Scan Profile QR",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = {
                            isTorchEnabled = !isTorchEnabled
                            cameraControlRef?.enableTorch(isTorchEnabled)
                        },
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .testTag("toggle_torch_scanner_button")
                    ) {
                        Icon(
                            if (isTorchEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                            contentDescription = "Torch",
                            tint = if (isTorchEnabled) Color.Yellow else Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.5f))

                // Viewfinder Reticle Box with Animated Scanning Laser
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(3.dp, Color(0xFFC084FC), RoundedCornerShape(24.dp))
                        .testTag("camera_scanner_viewfinder"),
                    contentAlignment = Alignment.Center
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "scan_laser")
                    val laserOffset by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 220f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2200, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "laser_y"
                    )

                    // Laser beam
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .offset(y = (laserOffset - 110).dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFFE879F9),
                                        Color.White,
                                        Color(0xFFE879F9),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Point camera at a MegaChat profile QR code",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.weight(1f))

                // Fast Emulator/Demo fallback: search or tap any existing peep to test scanning immediately
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.ime)
                        .padding(bottom = 16.dp)
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Or enter username / select peep to view profile:",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = manualQuery,
                            onValueChange = { manualQuery = it },
                            placeholder = { Text("@username or profile link", color = Color.Gray, fontSize = 13.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFC084FC),
                                unfocusedBorderColor = Color.Gray
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("scanner_manual_username_input")
                        )
                        Button(
                            onClick = {
                                if (manualQuery.isNotBlank()) {
                                    val user = ProfileQrCodeHelper.parseScannedProfileUsername(manualQuery)
                                    onScannedUser(user)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9333EA)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("scanner_search_username_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Find", tint = Color.White)
                        }
                    }

                    if (availablePeeps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(availablePeeps.take(6)) { p ->
                                Surface(
                                    onClick = {
                                        val u = p.handle.removePrefix("@").lowercase()
                                        onScannedUser(u)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.15f),
                                    modifier = Modifier.testTag("scanner_sample_peep_${p.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = p.name,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "@${p.handle.removePrefix("@")}",
                                            color = Color(0xFFE9D5FF),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
