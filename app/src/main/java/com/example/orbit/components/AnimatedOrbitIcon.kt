package com.example.orbit.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitPlanetStyle
import com.example.orbit.OrbitThemeSpec
import com.example.ui.components.ProfileQrCodeHelper
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberOrbitAnimationsEnabled(isDataSaverEnabled: Boolean): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = when (event) {
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val animatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    return isResumed && !isDataSaverEnabled && animatorScale > 0f
}

/**
 * Press-scale spring helper matching spec: press scale .96 (or .94 for FAB/circles, .97 for primary buttons).
 */
fun Modifier.orbitPressScaleClickable(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orbit_press_scale"
    )
    this
        .scale(scale)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            onClick = onClick
        )
}

/**
 * THE ONE reusable live AnimatedOrbitIcon component used across the entire app:
 * Chat info circle, Chats square FAB, Settings Orbit row, Create/Join/Summary headers.
 *
 * - Planet center fixed
 * - Elliptical ring tilted around it, tilt oscillates -18deg to -8deg (3.6s ease-in-out alternate)
 * - Primary satellite dot travels full ellipse continuously (2.4s linear infinite)
 * - Secondary smaller dot opposite side slower (3.8s linear infinite)
 * - Soft glow pulses (2.0s)
 * - Pauses when not visible / lifecycle paused; static when reduced motion or Data Saver ON
 */
@Composable
fun AnimatedOrbitIcon(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    planetColor: Color = Color.White,
    ringColor: Color = Color.White.copy(alpha = 0.9f),
    satelliteColor: Color = Color.White,
    glowColor: Color = Color(0xFFA78BFA),
    isDataSaverEnabled: Boolean = false
) {
    val animate = rememberOrbitAnimationsEnabled(isDataSaverEnabled)

    val angle1: Float
    val angle2: Float
    val tiltDeg: Float
    val glowAlpha: Float

    if (animate) {
        val transition = rememberInfiniteTransition(label = "animated_orbit_icon")
        val a1 by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "orbit_sat1"
        )
        val a2 by transition.animateFloat(
            initialValue = PI.toFloat(),
            targetValue = (3.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
            label = "orbit_sat2"
        )
        val tilt by transition.animateFloat(
            initialValue = -18f,
            targetValue = -8f,
            animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "orbit_tilt"
        )
        val glow by transition.animateFloat(
            initialValue = 0.22f,
            targetValue = 0.56f,
            animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "orbit_glow"
        )
        angle1 = a1
        angle2 = a2
        tiltDeg = tilt
        glowAlpha = glow
    } else {
        angle1 = 0.65f
        angle2 = 3.85f
        tiltDeg = -14f
        glowAlpha = 0.28f
    }

    Box(
        modifier = modifier
            .size(size)
            .clipToBounds()
            .semantics { contentDescription = "Orbit" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val minDim = minOf(this.size.width, this.size.height)
            val rx = minDim * 0.44f
            val ry = minDim * 0.19f
            val planetR = minDim * 0.21f
            val strokeW = (minDim * 0.068f).coerceAtLeast(1.2.dp.toPx())

            // Soft pulsing glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = minDim * 0.48f
                ),
                radius = minDim * 0.48f,
                center = Offset(cx, cy)
            )

            // Back arc of elliptical ring
            rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
                drawArc(
                    color = ringColor.copy(alpha = 0.52f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Back satellites
            val rad = Math.toRadians(tiltDeg.toDouble())
            val cosT = cos(rad).toFloat()
            val sinT = sin(rad).toFloat()

            fun satPos(a: Float): Pair<Offset, Boolean> {
                val lx = rx * cos(a)
                val ly = ry * sin(a)
                val wx = cx + lx * cosT - ly * sinT
                val wy = cy + lx * sinT + ly * cosT
                return Offset(wx, wy) to (sin(a) >= 0f)
            }

            val (p1, front1) = satPos(angle1)
            val (p2, front2) = satPos(angle2)
            val r1 = (minDim * 0.088f).coerceAtLeast(1.8.dp.toPx())
            val r2 = (minDim * 0.056f).coerceAtLeast(1.2.dp.toPx())

            if (!front1) drawCircle(color = satelliteColor.copy(alpha = 0.72f), radius = r1 * 0.85f, center = p1)
            if (!front2) drawCircle(color = satelliteColor.copy(alpha = 0.58f), radius = r2 * 0.85f, center = p2)

            // Center fixed planet
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(planetColor, planetColor.copy(alpha = 0.72f)),
                    center = Offset(cx - planetR * 0.28f, cy - planetR * 0.28f),
                    radius = planetR * 1.4f
                ),
                radius = planetR,
                center = Offset(cx, cy)
            )

            // Front arc of elliptical ring
            rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
                drawArc(
                    color = ringColor,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Front satellites
            if (front1) {
                drawCircle(color = glowColor.copy(alpha = 0.5f), radius = r1 * 1.7f, center = p1)
                drawCircle(color = satelliteColor, radius = r1, center = p1)
            }
            if (front2) {
                drawCircle(color = satelliteColor.copy(alpha = 0.92f), radius = r2, center = p2)
            }
        }
    }
}

/**
 * Procedural planet preview used across Theme Picker (50 planets), Create Theme row,
 * Host Controls Theme row, My Orbits rows, Summary, and Replay.
 * ZERO external images, ZERO storage buckets.
 */
@Composable
fun OrbitPlanetPreview(
    theme: OrbitThemeSpec,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    showSatellite: Boolean = true,
    isDataSaverEnabled: Boolean = false
) {
    val animate = rememberOrbitAnimationsEnabled(isDataSaverEnabled) && showSatellite
    val satAngle = if (animate) {
        val t = rememberInfiniteTransition(label = "planet_${theme.id}")
        val a by t.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
            label = "planet_sat"
        )
        a
    } else 0.7f

    Box(
        modifier = modifier
            .size(size)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val d = minOf(this.size.width, this.size.height)
            val pR = d * 0.30f
            val rx = d * 0.44f
            val ry = d * 0.14f

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.glowColor.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = d * 0.50f
                ),
                radius = d * 0.50f,
                center = Offset(cx, cy)
            )

            // Back ring
            rotate(-16f, Offset(cx, cy)) {
                drawArc(
                    color = theme.ringColor.copy(alpha = 0.48f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = (d * 0.036f).coerceAtLeast(1.2.dp.toPx()))
                )
            }

            // Planet sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = theme.planetColors,
                    center = Offset(cx - pR * 0.3f, cy - pR * 0.3f),
                    radius = pR * 1.65f
                ),
                radius = pR,
                center = Offset(cx, cy)
            )

            // Procedural surface texture hints
            when (theme.planetStyle) {
                OrbitPlanetStyle.EMBER, OrbitPlanetStyle.STRIPED -> {
                    for (i in -1..1) {
                        val yy = cy + i * pR * 0.36f
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(cx - pR * 0.72f, yy),
                            end = Offset(cx + pR * 0.72f, yy - pR * 0.10f),
                            strokeWidth = (pR * 0.14f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                OrbitPlanetStyle.CRATER -> {
                    drawCircle(Color.Black.copy(alpha = 0.18f), pR * 0.20f, Offset(cx + pR * 0.28f, cy - pR * 0.18f))
                    drawCircle(Color.Black.copy(alpha = 0.16f), pR * 0.14f, Offset(cx - pR * 0.30f, cy + pR * 0.26f))
                    drawCircle(Color.Black.copy(alpha = 0.12f), pR * 0.10f, Offset(cx + pR * 0.10f, cy + pR * 0.34f))
                }
                OrbitPlanetStyle.GALAXY, OrbitPlanetStyle.NEBULA, OrbitPlanetStyle.AURORA -> {
                    val swirl = Path().apply {
                        moveTo(cx - pR * 0.65f, cy + pR * 0.1f)
                        quadraticTo(cx, cy - pR * 0.55f, cx + pR * 0.65f, cy - pR * 0.05f)
                    }
                    drawPath(swirl, color = Color.White.copy(alpha = 0.28f), style = Stroke(width = pR * 0.16f, cap = StrokeCap.Round))
                }
                OrbitPlanetStyle.CRYSTAL, OrbitPlanetStyle.PRISM -> {
                    val facet = Path().apply {
                        moveTo(cx, cy - pR * 0.72f)
                        lineTo(cx + pR * 0.45f, cy)
                        lineTo(cx, cy + pR * 0.58f)
                        lineTo(cx - pR * 0.45f, cy)
                        close()
                    }
                    drawPath(facet, color = Color.White.copy(alpha = 0.22f))
                }
                OrbitPlanetStyle.RAINBOW -> {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color(0xFFF43F5E), Color(0xFFFBBF24), Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFF43F5E)),
                            center = Offset(cx, cy)
                        ),
                        radius = pR,
                        center = Offset(cx, cy)
                    )
                }
                OrbitPlanetStyle.OCEAN, OrbitPlanetStyle.PEARL, OrbitPlanetStyle.RINGED -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.26f),
                        radius = pR * 0.32f,
                        center = Offset(cx - pR * 0.30f, cy - pR * 0.30f)
                    )
                }
            }

            // Specular highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = pR * 0.18f,
                center = Offset(cx - pR * 0.34f, cy - pR * 0.36f)
            )

            // Front ring
            rotate(-16f, Offset(cx, cy)) {
                drawArc(
                    color = theme.ringColor.copy(alpha = 0.92f),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = (d * 0.036f).coerceAtLeast(1.2.dp.toPx()))
                )
            }

            if (showSatellite) {
                val rad = Math.toRadians(-16.0)
                val lx = rx * cos(satAngle)
                val ly = ry * sin(satAngle)
                val sx = cx + (lx * cos(rad) - ly * sin(rad)).toFloat()
                val sy = cy + (lx * sin(rad) + ly * cos(rad)).toFloat()
                drawCircle(color = theme.accent, radius = (d * 0.055f).coerceAtLeast(2.dp.toPx()), center = Offset(sx, sy))
            }
        }
    }
}

/**
 * Living theme-aware nebula background with blurred radial blobs and subtle dots.
 */
@Composable
fun OrbitBackdrop(
    theme: OrbitThemeSpec,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backgroundBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.blob1, Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.14f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.18f, h * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.blob2, Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.42f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.88f, h * 0.42f)
            )
            val dotColor = if (theme.isLight) theme.primary.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
            for (i in 0 until 24) {
                val dx = ((i * 73 + 19) % 100) / 100f * w
                val dy = ((i * 41 + 11) % 100) / 100f * h
                val dr = if (i % 4 == 0) 2.2.dp.toPx() else 1.2.dp.toPx()
                drawCircle(color = dotColor, radius = dr, center = Offset(dx, dy))
            }
        }
        content()
    }
}

/**
 * Reusable Orbit Invite QR Card.
 * Reuses existing ProfileQrCodeHelper.generateValidQrMatrix (ZXing already in app, zero new dependency).
 * White card radius 24, padding 18, QR 220dp no logo, monospace code under, tap enlarge/share in-memory.
 * Never overwrites or modifies user profile QR.
 */
@Composable
fun OrbitQrCard(
    inviteCode: String,
    theme: OrbitThemeSpec,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val shareUrl = remember(inviteCode) { OrbitInviteCodeHelper.buildShareUrl(inviteCode) }
    val qrMatrix = remember(shareUrl) { ProfileQrCodeHelper.generateValidQrMatrix(shareUrl) }
    var enlarged by remember { mutableStateOf(false) }

    fun shareQrImage() {
        runCatching {
            val px = 720
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(android.graphics.Color.WHITE)
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#1B1035")
                isAntiAlias = false
            }
            val margin = 54f
            val cell = (px - margin * 2f) / qrMatrix.size
            for (r in 0 until qrMatrix.size) {
                for (c in 0 until qrMatrix.size) {
                    if (qrMatrix.grid[r][c]) {
                        canvas.drawRect(margin + c * cell, margin + r * cell, margin + (c + 1) * cell, margin + (r + 1) * cell, paint)
                    }
                }
            }
            val file = File(context.cacheDir, "orbit_invite_qr.png")
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Join my Orbit on MegaChat Go:\n$shareUrl")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Orbit QR"))
        }.onFailure {
            Toast.makeText(context, "Could not share QR image", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .orbitPressScaleClickable(onClickLabel = "Enlarge Orbit QR") { enlarged = true }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(18.dp)
        ) {
            Canvas(modifier = Modifier.size(220.dp)) {
                val n = qrMatrix.size
                val cell = size.width / n
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        if (qrMatrix.grid[r][c]) {
                            drawRect(
                                color = Color(0xFF1B1035),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell + 0.5f, cell + 0.5f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = inviteCode,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF1B1035),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF1EAFF),
                    modifier = Modifier.orbitPressScaleClickable {
                        clipboard.setText(AnnotatedString(shareUrl))
                        Toast.makeText(context, "Invite link copied", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy link", tint = Color(0xFF6D28D9), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", color = Color(0xFF6D28D9), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.primary,
                    modifier = Modifier.orbitPressScaleClickable { shareQrImage() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share QR", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share QR", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (enlarged) {
        Dialog(onDismissRequest = { enlarged = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                border = BorderStroke(1.dp, theme.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Orbit QR Invite", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF1B1035))
                        IconButton(onClick = { enlarged = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close QR", tint = Color(0xFF1B1035))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Canvas(modifier = Modifier.size(260.dp)) {
                        val n = qrMatrix.size
                        val cell = size.width / n
                        for (r in 0 until n) {
                            for (c in 0 until n) {
                                if (qrMatrix.grid[r][c]) {
                                    drawRect(
                                        color = Color(0xFF1B1035),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell + 0.5f, cell + 0.5f)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(inviteCode, fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = Color(0xFF1B1035))
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = theme.primary,
                        modifier = Modifier.fillMaxWidth().height(48.dp).orbitPressScaleClickable { shareQrImage() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Share QR", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}
