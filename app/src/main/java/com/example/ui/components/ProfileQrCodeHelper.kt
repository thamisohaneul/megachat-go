package com.example.ui.components

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.PeepEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.EnumMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Generates genuine scannable 2D boolean QR Matrix using ZXing with Level H (30% error correction),
 * normalizes single-@ profile links (never @@), exports Threads-style Black & White PNG bitmaps,
 * and handles CameraX QR scanning.
 */
object ProfileQrCodeHelper {

    private const val QR_HOST_PREFIX = "https://megachat-go.vercel.app/"
    private val VALID_USERNAME_REGEX = Regex("^[A-Za-z0-9_.-]{1,64}$")

    /**
     * Normalizes any handle to have exactly 1x leading `@` (e.g. "tebogo", "@tebogo", "@@tebogo" -> "@tebogo").
     */
    fun normalizeSingleAtHandle(rawHandle: String?): String {
        val clean = rawHandle.orEmpty().trim().trimStart('@').trim()
        return if (clean.isBlank()) "@user" else "@$clean"
    }

    /**
     * Builds canonical link `https://megachat-go.vercel.app/@username` with 1x `@` ONLY.
     */
    fun buildProfileQrLink(usernameOrHandle: String?): String {
        val atHandle = normalizeSingleAtHandle(usernameOrHandle)
        return "$QR_HOST_PREFIX$atHandle"
    }

    /**
     * Reads `profile_qr_link` from DB if present (sanitizing any accidental `@@`),
     * otherwise generates canonical `https://megachat-go.vercel.app/@username`.
     */
    fun normalizeProfileQrLink(dbLink: String?, fallbackUsername: String?): String {
        val trimmed = dbLink.orEmpty().trim()
        if (trimmed.isBlank()) {
            return buildProfileQrLink(fallbackUsername)
        }
        val lower = trimmed.lowercase()
        val domainMarker = listOf(
            "megachatgo.vercel.app/",
            "megachat-go.vercel.app/",
            "megachat.app/"
        ).firstOrNull { lower.contains(it) }
        if (domainMarker != null) {
            val idx = lower.indexOf(domainMarker) + domainMarker.length
            val rawTail = trimmed.substring(idx).substringBefore("?").substringBefore("/").trim()
            val cleanUser = rawTail.trimStart('@').trim()
            return if (cleanUser.isNotBlank()) {
                "${QR_HOST_PREFIX}@$cleanUser"
            } else {
                buildProfileQrLink(fallbackUsername)
            }
        }
        return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed.replace("/@@", "/@")
        } else {
            buildProfileQrLink(trimmed)
        }
    }

    /**
     * Compact Black & White SVG representation of the QR code (Error Correction H - 30%)
     * used when backfilling `profile_qr_code` for existing accounts with NULL QR fields.
     */
    fun buildQrCodePayloadString(qrContent: String): String {
        val matrix = generateValidQrMatrix(qrContent)
        val n = matrix.size
        val sb = StringBuilder(n * 16)
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 $n $n\">")
        sb.append("<rect width=\"$n\" height=\"$n\" fill=\"#000000\"/>")
        sb.append("<path fill=\"#FFFFFF\" d=\"")
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (matrix.grid[r][c]) {
                    sb.append("M${c} ${r}h1v1h-1z")
                }
            }
        }
        sb.append("\"/></svg>")
        return sb.toString()
    }

    fun generateValidQrMatrix(content: String, targetGridSize: Int = 29): QrMatrixData {
        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.MARGIN, 0)
            }
            val bitMatrix = QRCodeWriter().encode(
                content.ifBlank { QR_HOST_PREFIX + "@user" },
                BarcodeFormat.QR_CODE,
                0,
                0,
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
            generateFallbackMatrix()
        }
    }

    private fun generateFallbackMatrix(): QrMatrixData {
        val size = 25
        val grid = Array(size) { BooleanArray(size) }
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

    fun parseScannedProfileTarget(rawText: String): ScannedProfileTarget {
        val qr = rawText.trim()
        if (qr.isBlank()) return ScannedProfileTarget()

        val lower = qr.lowercase()
        var userId: String? = null
        var username: String? = null

        when {
            lower.contains("megachatgo.vercel.app/") -> {
                val idx = lower.indexOf("megachatgo.vercel.app/") + "megachatgo.vercel.app/".length
                username = qr.substring(idx)
                    .substringBefore("?")
                    .substringBefore("#")
                    .substringBefore("/")
                    .trim()
                    .trimStart('@')
            }
            lower.contains("megachat-go.vercel.app/") -> {
                val idx = lower.indexOf("megachat-go.vercel.app/") + "megachat-go.vercel.app/".length
                username = qr.substring(idx)
                    .substringBefore("?")
                    .substringBefore("#")
                    .substringBefore("/")
                    .trim()
                    .trimStart('@')
            }
            lower.contains("megachat.app/@") -> {
                val idx = lower.indexOf("megachat.app/@") + "megachat.app/@".length
                username = qr.substring(idx)
                    .substringBefore("?")
                    .substringBefore("#")
                    .substringBefore("/")
                    .trim()
                    .trimStart('@')
            }
            lower.startsWith("megachat://profile/") || lower.startsWith("megachatgo://profile/") -> {
                val rawTarget = qr.substringAfter("profile/")
                    .substringBefore("?")
                    .substringBefore("/")
                    .trim()
                if (rawTarget.startsWith("@")) {
                    username = rawTarget.trimStart('@')
                } else {
                    userId = rawTarget
                }
            }
            lower.startsWith("https://megachatgo.app/u/") -> {
                userId = qr.substring("https://megachatgo.app/u/".length)
                    .substringBefore("?")
                    .substringBefore("/")
                    .trim()
            }
            qr.startsWith("@") -> {
                val candidate = qr.trimStart('@')
                    .substringBefore("?")
                    .substringBefore("/")
                    .trim()
                if (VALID_USERNAME_REGEX.matches(candidate)) {
                    username = candidate
                }
            }
            !qr.contains("://") && !qr.contains(" ") && VALID_USERNAME_REGEX.matches(qr) -> {
                username = qr.trimStart('@')
            }
        }

        return ScannedProfileTarget(
            userId = userId?.takeIf { it.isNotBlank() },
            username = username?.takeIf { it.isNotBlank() && VALID_USERNAME_REGEX.matches(it) }
        )
    }

    fun parseScannedProfileUsername(rawText: String): String {
        val target = parseScannedProfileTarget(rawText)
        return target.username?.trimStart('@')?.trim().orEmpty()
    }

    private suspend fun loadAvatarBitmapForQr(
        context: Context,
        avatarSource: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        val clean = avatarSource.trim()
        if (clean.isBlank() || clean == "MC") return@withContext null

        runCatching {
            when {
                clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true) -> {
                    val loader = ImageLoader(context)
                    val request = ImageRequest.Builder(context)
                        .data(clean)
                        .allowHardware(false)
                        .size(256)
                        .build()
                    val result = loader.execute(request)
                    if (result is SuccessResult) {
                        (result.drawable as? BitmapDrawable)?.bitmap
                    } else {
                        null
                    }
                }
                clean.startsWith("content://", ignoreCase = true) || clean.startsWith("file://", ignoreCase = true) -> {
                    val uri = Uri.parse(clean)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                clean.startsWith("drawable://", ignoreCase = true) -> {
                    val resName = clean.removePrefix("drawable://").trim()
                    val resId = resolveDrawableId(resName)
                    if (resId != null) BitmapFactory.decodeResource(context.resources, resId) else null
                }
                else -> {
                    val file = File(clean)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)
                    } else {
                        val resId = resolveDrawableId(clean)
                        if (resId != null) BitmapFactory.decodeResource(context.resources, resId) else null
                    }
                }
            }
        }.getOrNull()
    }

    /**
     * Generates a Threads-style Black & White high-contrast shareable PNG image:
     * - Solid Black background
     * - Pure White Level-H (30%) scannable QR code
     * - Small centered circular profile photo (max 12% of QR size) with White border
     * - White Bold `@username` below QR
     */
    suspend fun generateThreadsStyleQrPngBitmap(
        context: Context,
        qrLink: String,
        username: String,
        avatarSource: String,
        displayName: String = "",
        sizePx: Int = 1080
    ): Bitmap = withContext(Dispatchers.Default) {
        val widthPx = sizePx.coerceAtLeast(540)
        val heightPx = (widthPx * 1.24f).toInt()
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)

        // Pure Black background (Threads style)
        canvas.drawColor(android.graphics.Color.BLACK)

        val qrSize = widthPx * 0.72f
        val qrLeft = (widthPx - qrSize) / 2f
        val qrTop = widthPx * 0.14f

        val qrData = generateValidQrMatrix(qrLink)
        val gridSize = qrData.size
        val moduleSize = qrSize / gridSize
        val grid = qrData.grid
        val centerIndex = gridSize / 2
        val cutoutModules = (gridSize * 0.06f).toInt().coerceAtLeast(1)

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

        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        val blackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.FILL
        }

        val rectF = RectF()
        val moduleCorner = moduleSize * 0.36f
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (isFinderPattern(r, c) || isCenterCutout(r, c)) continue
                if (grid[r][c]) {
                    val left = qrLeft + c * moduleSize + moduleSize * 0.08f
                    val top = qrTop + r * moduleSize + moduleSize * 0.08f
                    rectF.set(left, top, left + moduleSize * 0.84f, top + moduleSize * 0.84f)
                    canvas.drawRoundRect(rectF, moduleCorner, moduleCorner, whitePaint)
                }
            }
        }

        fun drawFinder(startR: Int, startC: Int) {
            val x = qrLeft + startC * moduleSize
            val y = qrTop + startR * moduleSize
            val finderPx = 7 * moduleSize
            rectF.set(x, y, x + finderPx, y + finderPx)
            canvas.drawRoundRect(rectF, moduleSize * 1.8f, moduleSize * 1.8f, whitePaint)

            rectF.set(
                x + moduleSize,
                y + moduleSize,
                x + finderPx - moduleSize,
                y + finderPx - moduleSize
            )
            canvas.drawRoundRect(rectF, moduleSize * 1.2f, moduleSize * 1.2f, blackPaint)

            rectF.set(
                x + 2 * moduleSize,
                y + 2 * moduleSize,
                x + finderPx - 2 * moduleSize,
                y + finderPx - 2 * moduleSize
            )
            canvas.drawRoundRect(rectF, moduleSize * 0.9f, moduleSize * 0.9f, whitePaint)
        }

        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)

        // Small centered user profile pic (<= 12% of QR size) with crisp White border
        val qrCenterX = qrLeft + qrSize / 2f
        val qrCenterY = qrTop + qrSize / 2f
        val avatarDiameter = qrSize * 0.115f
        val avatarRadius = avatarDiameter / 2f
        val borderThickness = (qrSize * 0.008f).coerceAtLeast(4f)

        // Solid black halo + white border ring
        canvas.drawCircle(qrCenterX, qrCenterY, avatarRadius + borderThickness + 4f, blackPaint)
        canvas.drawCircle(qrCenterX, qrCenterY, avatarRadius + borderThickness, whitePaint)

        val avatarBitmap = loadAvatarBitmapForQr(context, avatarSource)
        if (avatarBitmap != null) {
            val scaled = Bitmap.createScaledBitmap(
                avatarBitmap,
                avatarDiameter.toInt().coerceAtLeast(32),
                avatarDiameter.toInt().coerceAtLeast(32),
                true
            )
            val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                val matrix = android.graphics.Matrix()
                matrix.setTranslate(qrCenterX - avatarRadius, qrCenterY - avatarRadius)
                shader.setLocalMatrix(matrix)
                this.shader = shader
            }
            canvas.drawCircle(qrCenterX, qrCenterY, avatarRadius, shaderPaint)
        } else {
            val fallbackBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(34, 34, 38)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(qrCenterX, qrCenterY, avatarRadius, fallbackBgPaint)
            val initials = displayName.trim().ifBlank { username.trimStart('@') }
                .take(2)
                .uppercase()
                .ifBlank { "MC" }
            val initialsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textAlign = Paint.Align.CENTER
                textSize = avatarDiameter * 0.44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textY = qrCenterY - (initialsPaint.descent() + initialsPaint.ascent()) / 2f
            canvas.drawText(initials, qrCenterX, textY, initialsPaint)
        }

        // @username below QR in White Bold (exactly 1x @)
        val normalizedHandle = normalizeSingleAtHandle(username)
        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = (widthPx * 0.056f).coerceIn(32f, 64f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val handleY = qrTop + qrSize + widthPx * 0.135f
        canvas.drawText(normalizedHandle, widthPx / 2f, handleY, handlePaint)

        bitmap
    }

    /**
     * Saves the Threads-style Black & White QR PNG bitmap into the device Gallery / Photos.
     */
    suspend fun saveQrBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        username: String
    ): Uri? = withContext(Dispatchers.IO) {
        val cleanHandle = normalizeSingleAtHandle(username).removePrefix("@").ifBlank { "profile" }
        val fileName = "MegaChatGo_QR_${cleanHandle}_${System.currentTimeMillis()}.png"
        runCatching {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MegaChatGo")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext null
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            uri
        }.getOrNull()
    }

    /**
     * Writes the Threads-style PNG bitmap to cacheDir and exposes a FileProvider `content://` URI for Share Sheet.
     */
    suspend fun createShareableQrPngUri(
        context: Context,
        bitmap: Bitmap,
        username: String
    ): Uri? = withContext(Dispatchers.IO) {
        val cleanHandle = normalizeSingleAtHandle(username).removePrefix("@").ifBlank { "profile" }
        runCatching {
            val shareDir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
            val outFile = File(shareDir, "megachat_qr_$cleanHandle.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    }
}

data class ScannedProfileTarget(
    val userId: String? = null,
    val username: String? = null
)

data class QrMatrixData(
    val grid: Array<BooleanArray>,
    val size: Int
)

/**
 * Genuine scannable QR Canvas rendering authentic modules from ZXing Level-H (30% ECC) matrix
 * with high-contrast colors (Black & White Threads style by default) and small central cutout (<= 12%).
 */
@Composable
fun GenuineProfileQrCanvas(
    qrContent: String,
    dotColor: Color = Color.White,
    backgroundColor: Color = Color.Black,
    modifier: Modifier = Modifier,
    cutoutRadiusRatio: Float = 0.06f
) {
    val qrData = remember(qrContent) {
        ProfileQrCodeHelper.generateValidQrMatrix(qrContent)
    }

    Canvas(modifier = modifier) {
        val gridSize = qrData.size
        val quietModules = 2f
        val moduleSize = size.width / (gridSize + quietModules * 2f)
        val originOffset = quietModules * moduleSize
        val grid = qrData.grid

        // High-contrast background (Black in Threads style)
        drawRect(color = backgroundColor)

        val centerIndex = gridSize / 2
        val cutoutModules = (gridSize * cutoutRadiusRatio).toInt().coerceAtLeast(1)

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

        // Draw regular data modules as crisp rounded squircles
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (isFinderPattern(r, c) || isCenterCutout(r, c)) continue
                if (grid[r][c]) {
                    drawRoundRect(
                        color = dotColor,
                        topLeft = Offset(
                            originOffset + c * moduleSize + moduleSize * 0.08f,
                            originOffset + r * moduleSize + moduleSize * 0.08f
                        ),
                        size = Size(moduleSize * 0.84f, moduleSize * 0.84f),
                        cornerRadius = CornerRadius(moduleSize * 0.36f)
                    )
                }
            }
        }

        // Helper to draw authentic eye finder patterns
        fun drawFinder(startR: Int, startC: Int) {
            val x = originOffset + startC * moduleSize
            val y = originOffset + startR * moduleSize
            val finderPixelSize = 7 * moduleSize

            // Outer rounded square
            drawRoundRect(
                color = dotColor,
                topLeft = Offset(x, y),
                size = Size(finderPixelSize, finderPixelSize),
                cornerRadius = CornerRadius(moduleSize * 1.8f)
            )
            // Inner cutout matching backgroundColor
            drawRoundRect(
                color = backgroundColor,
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

        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)
    }
}

/**
 * In-App Camera QR Scanner dialog that scans other users' profile QR codes with the camera,
 * decodes the username/link, and resolves the profile from DB.
 */
@Composable
fun ProfileQrCameraScannerDialog(
    availablePeeps: List<PeepEntity> = emptyList(),
    onDismiss: () -> Unit,
    onScannedUser: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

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
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val hasScannedGuard = remember { AtomicBoolean(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(cameraControlRef, previewViewRef) {
        val control = cameraControlRef ?: return@LaunchedEffect
        val pv = previewViewRef ?: return@LaunchedEffect
        while (!hasScannedGuard.get()) {
            runCatching {
                val factory = pv.meteringPointFactory
                val centerPoint = factory.createPoint(0.5f, 0.5f)
                val action = FocusMeteringAction.Builder(
                    centerPoint,
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
                )
                    .setAutoCancelDuration(2, TimeUnit.SECONDS)
                    .build()
                control.startFocusAndMetering(action)
            }
            delay(2000L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
            runCatching { analysisExecutor.shutdown() }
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
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            setOnClickListener {
                                val ctrl = cameraControlRef ?: return@setOnClickListener
                                runCatching {
                                    val pt = meteringPointFactory.createPoint(0.5f, 0.5f)
                                    val action = FocusMeteringAction.Builder(
                                        pt,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                    )
                                        .setAutoCancelDuration(2, TimeUnit.SECONDS)
                                        .build()
                                    ctrl.startFocusAndMetering(action)
                                }
                            }
                        }
                        previewViewRef = previewView
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                        cameraProviderFuture.addListener({
                            val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
                            cameraProviderRef = cameraProvider
                            val resolutionSelector = ResolutionSelector.Builder()
                                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        android.util.Size(1280, 720),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                            val preview = Preview.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .build()
                                .also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            val multiFormatReader = MultiFormatReader().apply {
                                val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
                                    put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
                                    put(DecodeHintType.ALSO_INVERTED, true)
                                    put(DecodeHintType.TRY_HARDER, true)
                                }
                                setHints(hints)
                            }

                            imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                if (hasScannedGuard.get()) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                try {
                                    val yPlane = imageProxy.planes.firstOrNull()
                                    if (yPlane != null) {
                                        val buffer: ByteBuffer = yPlane.buffer
                                        val width = imageProxy.width
                                        val height = imageProxy.height
                                        val rowStride = yPlane.rowStride
                                        val pixelStride = yPlane.pixelStride
                                        val yBytes = ByteArray(width * height)
                                        buffer.rewind()
                                        if (pixelStride == 1 && rowStride == width) {
                                            buffer.get(yBytes, 0, minOf(buffer.remaining(), yBytes.size))
                                        } else {
                                            val rowBuf = ByteArray(rowStride)
                                            for (r in 0 until height) {
                                                val remaining = buffer.remaining()
                                                if (remaining <= 0) break
                                                val toRead = minOf(rowStride, remaining)
                                                buffer.get(rowBuf, 0, toRead)
                                                if (pixelStride == 1) {
                                                    System.arraycopy(rowBuf, 0, yBytes, r * width, minOf(width, toRead))
                                                } else {
                                                    for (c in 0 until width) {
                                                        val srcIdx = c * pixelStride
                                                        if (srcIdx < toRead) yBytes[r * width + c] = rowBuf[srcIdx]
                                                    }
                                                }
                                            }
                                        }

                                        val cropW = (width * 0.78f).toInt().coerceIn(1, width)
                                        val cropH = (height * 0.78f).toInt().coerceIn(1, height)
                                        val cropLeft = (width - cropW) / 2
                                        val cropTop = (height - cropH) / 2
                                        val centerSource = PlanarYUVLuminanceSource(
                                            yBytes, width, height, cropLeft, cropTop, cropW, cropH, false
                                        )
                                        val fullSource = PlanarYUVLuminanceSource(
                                            yBytes, width, height, 0, 0, width, height, false
                                        )

                                        val candidates = listOf(
                                            BinaryBitmap(HybridBinarizer(centerSource)),
                                            BinaryBitmap(GlobalHistogramBinarizer(centerSource)),
                                            BinaryBitmap(HybridBinarizer(fullSource)),
                                            BinaryBitmap(GlobalHistogramBinarizer(fullSource))
                                        )

                                        var decodedText: String? = null
                                        for (bitmap in candidates) {
                                            val res = runCatching { multiFormatReader.decodeWithState(bitmap) }.getOrNull()
                                            multiFormatReader.reset()
                                            val txt = res?.text
                                            if (!txt.isNullOrBlank()) {
                                                decodedText = txt
                                                break
                                            }
                                        }

                                        if (!decodedText.isNullOrBlank() && hasScannedGuard.compareAndSet(false, true)) {
                                            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                                            runCatching {
                                                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                                                tg.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
                                            }
                                            ContextCompat.getMainExecutor(ctx).execute {
                                                onScannedUser(decodedText)
                                            }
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
                        "Allow camera access to scan profile QR codes, or enter a username below.",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                    ) {
                        Text("Enable Camera", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.ime)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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

                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.5.dp, Color.White, RoundedCornerShape(24.dp))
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

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .offset(y = (laserOffset - 110).dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.7f),
                                        Color.White,
                                        Color.White.copy(alpha = 0.7f),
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.ime)
                        .padding(bottom = 16.dp)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Or enter username / profile link:",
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
                                focusedBorderColor = Color.White,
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
                                    onScannedUser(manualQuery)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("scanner_search_username_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Find", tint = Color.Black)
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
                                        onScannedUser(buildProfileQrLinkSafe(p.handle))
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.14f),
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
                                            text = ProfileQrCodeHelper.normalizeSingleAtHandle(p.handle),
                                            color = Color.White.copy(alpha = 0.72f),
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

private fun buildProfileQrLinkSafe(handle: String): String =
    ProfileQrCodeHelper.buildProfileQrLink(handle)
