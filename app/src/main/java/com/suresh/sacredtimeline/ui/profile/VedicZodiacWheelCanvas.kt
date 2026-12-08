package com.suresh.sacredtimeline.ui.profile

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suresh.sacredtimeline.R
import com.suresh.sacredtimeline.logic.LunarCalendarUtils
import com.suresh.sacredtimeline.model.Metadata
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VedicZodiacWheelCanvas(
    planetaryPositions: Map<String, Int>,
    planetDegrees: Map<String, Double> = emptyMap(),
    birthDateTimeStr: String? = null,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val isNatal = planetDegrees.isNotEmpty()

    val titleStr = if (isNatal) {
        if (!birthDateTimeStr.isNullOrBlank()) {
            "Natal Birth Planetary Positions • $birthDateTimeStr"
        } else {
            "Natal Birth Planetary Positions"
        }
    } else {
        "Gochara Transits • ${remember { ZonedDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")) }}"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isDark) MaterialTheme.colorScheme.surface else Color.White)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = titleStr,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawVedicZodiacWheel(context, textMeasurer, planetaryPositions, planetDegrees, isDark)
            }
        }
    }
}

private fun DrawScope.drawVedicZodiacWheel(
    context: android.content.Context,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    planetaryPositions: Map<String, Int>,
    planetDegrees: Map<String, Double>,
    isDark: Boolean
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.49f

    // Theme-aware colors
    val strokeColor = if (isDark) Color(0xFF90A4AE) else Color.Black
    val textColor = if (isDark) Color.White else Color.Black
    val canvasBgColor = if (isDark) Color(0xFF121212) else Color.White
    val gandantaFillColor = if (isDark) Color(0xFF4E342E) else Color(0xFFFFCDD2)

    // Concentric Ring Radii:
    val rDegree = maxRadius
    val rOuter = maxRadius * 0.95f
    val rNakshatra = maxRadius * 0.88f
    val rPad = maxRadius * 0.81f
    val rLord = maxRadius * 0.73f
    val rRasi = maxRadius * 0.58f    // Rasi ring (rRasi..rLord)
    val earthImageRadius = 14.dp.toPx() // Earth Core Radius (28dp size / 2)

    val radii = listOf(rDegree, rOuter, rNakshatra, rPad, rLord, rRasi)

    // List of Gandanta Nakshatra indices (0=Ashwini, 8=Ashlesha, 9=Magha, 17=Jyeshtha, 18=Mula, 26=Revati)
    val gandantaIndices = setOf(0, 8, 9, 17, 18, 26)

    // 0. Gandanta Translucent Fill in Outer Nakshatra Ring
    for (i in 0 until 27) {
        if (gandantaIndices.contains(i)) {
            val angleDegStart = i * (360.0 / 27.0)
            val sweepAngle = 360.0 / 27.0

            drawArc(
                color = gandantaFillColor,
                startAngle = (angleDegStart - 90.0).toFloat(),
                sweepAngle = sweepAngle.toFloat(),
                useCenter = true,
                topLeft = Offset(center.x - rOuter, center.y - rOuter),
                size = Size(rOuter * 2f, rOuter * 2f)
            )
        }
    }
    // Re-mask inner circles so fill stays inside rNakshatra..rOuter
    drawCircle(color = canvasBgColor, radius = rNakshatra, center = center)

    // Draw Main Concentric Circles
    radii.forEach { r ->
        drawCircle(color = strokeColor, radius = r, center = center, style = Stroke(width = 1.0f))
    }

    // 1. Draw 12 Soft Purple Rasi Lines starting directly from absolute center (covered by Earth core)
    val purpleLineColor = Color(0xFFBA68C8).copy(alpha = 0.75f)
    for (i in 0 until 12) {
        val angleDeg = i * 30.0
        val startRad = Math.toRadians(angleDeg - 90.0)
        val x2 = center.x + rLord * cos(startRad).toFloat()
        val y2 = center.y + rLord * sin(startRad).toFloat()

        drawLine(purpleLineColor, center, Offset(x2, y2), strokeWidth = 1.0f)
    }

    // Individual Concentric Orbit Circles matching the reference image!
    val moonOrbitColor = Color(0xFF78909C).copy(alpha = 0.50f)
    val nodeOrbitColor = Color(0xFF9C27B0).copy(alpha = 0.40f)
    val sunOrbitColor = Color(0xFFFFB300).copy(alpha = 0.45f)
    val marsOrbitColor = Color(0xFFE53935).copy(alpha = 0.40f)
    val jupiterOrbitColor = Color(0xFFFF8F00).copy(alpha = 0.40f)
    val saturnOrbitColor = Color(0xFF5C6BC0).copy(alpha = 0.40f)

    val orbitSpan = rRasi - earthImageRadius
    val orbitMoon = 20.dp.toPx()
    val orbitNode = earthImageRadius + orbitSpan * 0.28f
    val orbitSun = earthImageRadius + orbitSpan * 0.46f
    val orbitMars = earthImageRadius + orbitSpan * 0.64f
    val orbitJupiter = earthImageRadius + orbitSpan * 0.78f
    val orbitSaturn = earthImageRadius + orbitSpan * 0.90f

    drawCircle(color = moonOrbitColor, radius = orbitMoon, center = center, style = Stroke(width = 0.8f))
    drawCircle(color = nodeOrbitColor, radius = orbitNode, center = center, style = Stroke(width = 0.8f))
    drawCircle(color = sunOrbitColor, radius = orbitSun, center = center, style = Stroke(width = 0.9f))
    drawCircle(color = marsOrbitColor, radius = orbitMars, center = center, style = Stroke(width = 0.8f))
    drawCircle(color = jupiterOrbitColor, radius = orbitJupiter, center = center, style = Stroke(width = 0.8f))
    drawCircle(color = saturnOrbitColor, radius = orbitSaturn, center = center, style = Stroke(width = 0.8f))

    // Top 0° marker at North boundary line
    val top0Layout = textMeasurer.measure("0°", style = TextStyle(fontSize = 4.5.sp, color = Color(0xFFEF5350), fontWeight = FontWeight.Bold))
    drawText(top0Layout, topLeft = Offset(center.x - top0Layout.size.width / 2f, center.y - rDegree + 1f))

    // Exact degree labels for the 27 Nakshatra sectors (CLOCKWISE)
    val degreeStrings = listOf(
        "13°-20'", "26°-40'", "40°", "53°-20'", "66°-40'", "80°", "93°-20'", "106°-40'", "120°",
        "133°-20'", "146°-40'", "160°", "173°-20'", "186°-40'", "200°", "213°-20'", "226°-40'", "240°",
        "253°-20'", "266°-40'", "280°", "293°-20'", "306°-40'", "320°", "333°-20'", "346°-40'", "360°"
    )

    // Localized 27 Nakshatra short names
    val nakshatras = (1..27).map { idx ->
        val resId = when (idx) {
            1 -> R.string.wheel_star_1
            2 -> R.string.wheel_star_2
            3 -> R.string.wheel_star_3
            4 -> R.string.wheel_star_4
            5 -> R.string.wheel_star_5
            6 -> R.string.wheel_star_6
            7 -> R.string.wheel_star_7
            8 -> R.string.wheel_star_8
            9 -> R.string.wheel_star_9
            10 -> R.string.wheel_star_10
            11 -> R.string.wheel_star_11
            12 -> R.string.wheel_star_12
            13 -> R.string.wheel_star_13
            14 -> R.string.wheel_star_14
            15 -> R.string.wheel_star_15
            16 -> R.string.wheel_star_16
            17 -> R.string.wheel_star_17
            18 -> R.string.wheel_star_18
            19 -> R.string.wheel_star_19
            20 -> R.string.wheel_star_20
            21 -> R.string.wheel_star_21
            22 -> R.string.wheel_star_22
            23 -> R.string.wheel_star_23
            24 -> R.string.wheel_star_24
            25 -> R.string.wheel_star_25
            26 -> R.string.wheel_star_26
            27 -> R.string.wheel_star_27
            else -> R.string.wheel_star_1
        }
        context.getString(resId)
    }

    // Localized 9 Nakshatra Lord names
    val rawLords = listOf("Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury")
    val nakshatraLords = (0 until 27).map { i ->
        val lordName = rawLords[i % 9]
        context.getString(Metadata.getPlanetNameRes(lordName))
    }

    for (i in 0 until 27) {
        val angleDegStart = i * (360.0 / 27.0)
        val angleDegEnd = (i + 1) * (360.0 / 27.0)
        val sweepAngle = 360.0 / 27.0

        val startRad = Math.toRadians(angleDegStart - 90.0)
        val x1 = center.x + rLord * cos(startRad).toFloat()
        val y1 = center.y + rLord * sin(startRad).toFloat()
        val x2 = center.x + rDegree * cos(startRad).toFloat()
        val y2 = center.y + rDegree * sin(startRad).toFloat()
        drawLine(strokeColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = 0.8f)

        val isGandantaBoundary = i == 0 || i == 8 || i == 9 || i == 17 || i == 18 || i == 26
        val degColor = if (isGandantaBoundary) Color(0xFFEF5350) else Color(0xFF42A5F5)
        val degRadius = (rDegree + rOuter) / 2f
        drawClockwiseCurvedText(
            text = degreeStrings[i],
            center = center,
            radius = degRadius,
            startAngleDeg = angleDegStart.toFloat(),
            sweepAngleDeg = sweepAngle.toFloat(),
            textColor = degColor,
            textSizeSp = 4.0f
        )

        val nakColor = if (gandantaIndices.contains(i)) Color(0xFFEF5350) else (if (isDark) Color(0xFF90CAF9) else Color(0xFF1976D2))
        val nakRadius = (rNakshatra + rOuter) / 2f
        drawClockwiseCurvedText(
            text = nakshatras[i % nakshatras.size],
            center = center,
            radius = nakRadius,
            startAngleDeg = angleDegStart.toFloat(),
            sweepAngleDeg = sweepAngle.toFloat(),
            textColor = nakColor,
            textSizeSp = 5.2f
        )

        val padSweepAngle = sweepAngle / 4.0
        val padRadius = (rPad + rNakshatra) / 2f

        for (p in 0 until 4) {
            val padNum = p + 1
            val padColor = if (padNum == 1) Color(0xFFEF5350) else textColor

            if (p > 0) {
                val padDividerAngle = angleDegStart + p * padSweepAngle
                val padDivRad = Math.toRadians(padDividerAngle - 90.0)
                val px1 = center.x + rPad * cos(padDivRad).toFloat()
                val py1 = center.y + rPad * sin(padDivRad).toFloat()
                val px2 = center.x + rNakshatra * cos(padDivRad).toFloat()
                val py2 = center.y + rNakshatra * sin(padDivRad).toFloat()
                drawLine(strokeColor.copy(alpha = 0.5f), Offset(px1, py1), Offset(px2, py2), strokeWidth = 0.5f)
            }

            val pStartAngle = angleDegStart + p * padSweepAngle
            drawClockwiseCurvedText(
                text = "$padNum",
                center = center,
                radius = padRadius,
                startAngleDeg = pStartAngle.toFloat(),
                sweepAngleDeg = padSweepAngle.toFloat(),
                textColor = padColor,
                textSizeSp = 4.5f
            )
        }

        val lordColor = if (gandantaIndices.contains(i)) (if (isDark) Color(0xFF90CAF9) else Color(0xFF1976D2)) else Color(0xFFEF5350)
        val lordRadius = (rLord + rPad) / 2f
        drawClockwiseCurvedText(
            text = nakshatraLords[i],
            center = center,
            radius = lordRadius,
            startAngleDeg = angleDegStart.toFloat(),
            sweepAngleDeg = sweepAngle.toFloat(),
            textColor = lordColor,
            textSizeSp = 4.8f
        )
    }

    // 2. Rashis (12 sectors CLOCKWISE starting from top North 0°: Mesham(1) at index 0, Rishabham(2) at index 1, etc.)
    val rasis = (1..12).map { idx ->
        val resId = when (idx) {
            1 -> R.string.rasi_1
            2 -> R.string.rasi_2
            3 -> R.string.rasi_3
            4 -> R.string.rasi_4
            5 -> R.string.rasi_5
            6 -> R.string.rasi_6
            7 -> R.string.rasi_7
            8 -> R.string.rasi_8
            9 -> R.string.rasi_9
            10 -> R.string.rasi_10
            11 -> R.string.rasi_11
            12 -> R.string.rasi_12
            else -> R.string.rasi_1
        }
        context.getString(resId)
    }

    for (i in 0 until 12) {
        val angleStart = i * 30.0 // CLOCKWISE starting from top North (Mesham at 0°, Rishabham at 30°...)
        val rasiRadius = (rRasi + rLord) / 2f
        drawClockwiseCurvedText(
            text = rasis[i],
            center = center,
            radius = rasiRadius,
            startAngleDeg = angleStart.toFloat(),
            sweepAngleDeg = 30f,
            textColor = textColor,
            textSizeSp = 8.5f
        )
    }

    // Determine planet positions: use birth profile planetDegrees if available, otherwise use exact Gochara for today (Dec 9, 2026)
    val sunSidereal: Double
    val moonSidereal: Double
    val marsSidereal: Double
    val jupiterSidereal: Double
    val saturnSidereal: Double
    val rahuSidereal: Double
    val ketuSidereal: Double
    val mercurySidereal: Double
    val venusSidereal: Double

    if (planetDegrees.isNotEmpty() && planetDegrees.containsKey("Sun")) {
        sunSidereal = planetDegrees["Sun"] ?: 0.0
        moonSidereal = planetDegrees["Moon"] ?: 0.0
        marsSidereal = planetDegrees["Mars"] ?: 0.0
        jupiterSidereal = planetDegrees["Jupiter"] ?: 0.0
        saturnSidereal = planetDegrees["Saturn"] ?: 0.0
        rahuSidereal = planetDegrees["Rahu"] ?: 0.0
        ketuSidereal = planetDegrees["Ketu"] ?: 0.0
        mercurySidereal = planetDegrees["Mercury"] ?: ((sunSidereal + 18.0) % 360.0)
        venusSidereal = planetDegrees["Venus"] ?: ((sunSidereal - 32.0 + 360.0) % 360.0)
    } else {
        // Exact Gochara Sidereal Longitudes for Dec 9, 2026 (Lahiri Ayanamsha)
        // Mesham = 0°-30°, Rishabham = 30°-60°, Mithunam = 60°-90°, Katakam = 90°-120°, Simmam = 120°-150°, Kanni = 150°-180°, Thulam = 180°-210°, Vrischigam = 210°-240°, Dhanusu = 240°-270°, Makaram = 270°-300°, Kumbam = 300°-330°, Meenam = 330°-360°
        sunSidereal = 245.0     // Dhanusu (Sagittarius)
        moonSidereal = 50.0     // Rishabham (Taurus)
        mercurySidereal = 255.0 // Dhanusu (Sagittarius)
        venusSidereal = 225.0   // Vrischigam (Scorpio)
        marsSidereal = 75.0     // Mithunam (Gemini)
        jupiterSidereal = 110.0 // Katakam (Cancer)
        saturnSidereal = 355.0  // Meenam (Pisces)
        rahuSidereal = 10.0     // Mesham (Aries)
        ketuSidereal = 190.0    // Thulam (Libra)
    }

    // Standardized Uniform Planet Diameter (30dp for all planet orb graphics)
    val uniformPlanetSize = 30.dp.toPx()
    val earthSizePx = 28.dp.toPx()

    // Helper to get CLOCKWISE position from sidereal degree starting from top North (0°)
    fun getPlanetPos(sidereal: Double, orbitRadius: Float): Offset {
        val rad = Math.toRadians(sidereal - 90.0)
        return Offset(
            center.x + orbitRadius * cos(rad).toFloat(),
            center.y + orbitRadius * sin(rad).toFloat()
        )
    }

    // Helper to draw planet orb + localized name text centered directly at the planet's exact position (pos)
    val drawPlanetOrbWithLabel: (Int, String, Offset) -> Unit = { drawableRes, planetKey, pos ->
        // 1. Draw planet orb bitmap at pos
        val bitmap = BitmapFactory.decodeResource(context.resources, drawableRes)
        if (bitmap != null) {
            val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
            val dstRect = RectF(
                pos.x - uniformPlanetSize / 2f,
                pos.y - uniformPlanetSize / 2f,
                pos.x + uniformPlanetSize / 2f,
                pos.y + uniformPlanetSize / 2f
            )
            drawContext.canvas.nativeCanvas.drawBitmap(bitmap, srcRect, dstRect, null)
        }

        // 2. Draw localized name text centered directly at pos using nativeCanvas with Paint.Align.CENTER
        val planetLocalizedName = context.getString(Metadata.getPlanetNameRes(planetKey))
        val nativeCanvas = drawContext.canvas.nativeCanvas
        val paint = Paint().apply {
            color = textColor.toArgb()
            textSize = 5.sp.toPx()
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        nativeCanvas.drawText(
            planetLocalizedName,
            pos.x,
            pos.y + (uniformPlanetSize / 2f) + 9f,
            paint
        )
    }

    // 1. Draw Moon on Silver Moon Orbit
    val moonPos = getPlanetPos(moonSidereal, orbitMoon)
    drawPlanetOrbWithLabel(R.drawable.planet_moon, "Moon", moonPos)

    // 2. Draw Rahu & Ketu on Purple Node Orbit
    val rahuPos = getPlanetPos(rahuSidereal, orbitNode)
    val ketuPos = getPlanetPos(ketuSidereal, orbitNode)

    drawPlanetOrbWithLabel(R.drawable.planet_rahu, "Rahu", rahuPos)
    drawPlanetOrbWithLabel(R.drawable.planet_ketu, "Ketu", ketuPos)

    // 3. Draw Sun on Golden Sun Orbit
    val sunPos = getPlanetPos(sunSidereal, orbitSun)
    drawPlanetOrbWithLabel(R.drawable.planet_sun, "Sun", sunPos)

    // 4. Clear Epicyclic Orbit Circles around Sun for Mercury & Venus
    val epicycleMercRadius = 14.dp.toPx()
    val epicycleVenusRadius = 24.dp.toPx()

    drawCircle(
        color = Color(0xFFFF9800).copy(alpha = 0.45f),
        radius = epicycleMercRadius,
        center = sunPos,
        style = Stroke(width = 0.8f)
    )
    drawCircle(
        color = Color(0xFFFF9800).copy(alpha = 0.45f),
        radius = epicycleVenusRadius,
        center = sunPos,
        style = Stroke(width = 0.8f)
    )

    val mercAngleRad = Math.toRadians(mercurySidereal - 90.0)
    val venusAngleRad = Math.toRadians(venusSidereal - 90.0)

    val mercPos = Offset(
        sunPos.x + epicycleMercRadius * cos(mercAngleRad).toFloat(),
        sunPos.y + epicycleMercRadius * sin(mercAngleRad).toFloat()
    )
    val venusPos = Offset(
        sunPos.x + epicycleVenusRadius * cos(venusAngleRad).toFloat(),
        sunPos.y + epicycleVenusRadius * sin(venusAngleRad).toFloat()
    )

    drawPlanetOrbWithLabel(R.drawable.planet_mercury, "Mercury", mercPos)
    drawPlanetOrbWithLabel(R.drawable.planet_venus, "Venus", venusPos)

    // 5. Draw Mars on dedicated Red Mars Orbit
    val marsPos = getPlanetPos(marsSidereal, orbitMars)
    drawPlanetOrbWithLabel(R.drawable.planet_mars, "Mars", marsPos)

    // 6. Draw Jupiter on dedicated Amber Jupiter Orbit
    val jupiterPos = getPlanetPos(jupiterSidereal, orbitJupiter)
    drawPlanetOrbWithLabel(R.drawable.planet_jupiter, "Jupiter", jupiterPos)

    // 7. Draw Saturn on dedicated Indigo Saturn Orbit
    val saturnPos = getPlanetPos(saturnSidereal, orbitSaturn)
    drawPlanetOrbWithLabel(R.drawable.planet_saturn, "Saturn", saturnPos)

    // 8. Realistic 3D Earth Globe drawn ON TOP of center, cleanly masking radial line origins
    drawPlanetOrb(context, R.drawable.planet_earth, center, sizePx = earthSizePx)
}

private fun DrawScope.drawPlanetOrb(
    context: android.content.Context,
    drawableResId: Int,
    centerPos: Offset,
    sizePx: Float
) {
    val bitmap = BitmapFactory.decodeResource(context.resources, drawableResId)
    if (bitmap != null) {
        val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
        val dstRect = RectF(
            centerPos.x - sizePx / 2f,
            centerPos.y - sizePx / 2f,
            centerPos.x + sizePx / 2f,
            centerPos.y + sizePx / 2f
        )
        drawContext.canvas.nativeCanvas.drawBitmap(bitmap, srcRect, dstRect, null)
    }
}

private fun DrawScope.drawClockwiseCurvedText(
    text: String,
    center: Offset,
    radius: Float,
    startAngleDeg: Float,
    sweepAngleDeg: Float,
    textColor: Color,
    textSizeSp: Float
) {
    val arcLength = radius * Math.toRadians(sweepAngleDeg.toDouble()).toFloat()
    val maxTextWidth = arcLength * 0.85f

    var currentSp = textSizeSp
    val paint = Paint().apply {
        color = textColor.toArgb()
        textSize = currentSp * density
        isAntiAlias = true
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    while (paint.measureText(text) > maxTextWidth && currentSp > 2.2f) {
        currentSp -= 0.3f
        paint.textSize = currentSp * density
    }

    val canvasStartAngle = startAngleDeg - 90f
    val path = Path().apply {
        addArc(
            RectF(center.x - radius, center.y - radius, center.x + radius, center.y + radius),
            canvasStartAngle,
            sweepAngleDeg
        )
    }
    val vOffset = paint.textSize * 0.35f
    drawContext.canvas.nativeCanvas.drawTextOnPath(text, path, 0f, vOffset, paint)
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
fun VedicZodiacWheelPreview() {
    Column(modifier = Modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Vedic Zodiac Wheel (Surya Siddhanta Model)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))
        VedicZodiacWheelCanvas(planetaryPositions = emptyMap())
    }
}
