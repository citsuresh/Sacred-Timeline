package com.suresh.sacredtimeline.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suresh.sacredtimeline.R
import com.suresh.sacredtimeline.model.Metadata
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VedicZodiacWheelCanvas(
    planetaryPositions: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(440.dp)
            .background(Color.White)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawVedicZodiacWheel(context, textMeasurer, planetaryPositions)
        }
    }
}

private fun DrawScope.drawVedicZodiacWheel(
    context: android.content.Context,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    planetaryPositions: Map<String, Int>
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.49f

    // Refined Radii for concentric rings
    val rDegree = maxRadius
    val rOuter = maxRadius * 0.95f
    val rNakshatra = maxRadius * 0.85f
    val rPad = maxRadius * 0.73f
    val rLord = maxRadius * 0.62f
    val rRasi = maxRadius * 0.48f
    val rInner = maxRadius * 0.26f

    // Draw Concentric Circles
    val radii = listOf(rDegree, rOuter, rNakshatra, rPad, rLord, rRasi, rInner)
    radii.forEach { r ->
        drawCircle(color = Color.Black, radius = r, center = center, style = Stroke(width = 1.0f))
    }

    // List of Gandanta Nakshatra indices (0=Ashwini, 8=Ashlesha, 9=Magha, 17=Jyeshtha, 18=Mula, 26=Revati)
    val gandantaIndices = setOf(0, 8, 9, 17, 18, 26)

    // 0. Gandanta Red Hatched / Translucent Fill in Outer Nakshatra Ring
    for (i in 0 until 27) {
        if (gandantaIndices.contains(i)) {
            val angleDegStart = i * (360.0 / 27.0)
            val sweepAngle = 360.0 / 27.0
            val startRadAngle = -angleDegStart - 90.0 - sweepAngle // CLOCKWISE

            drawArc(
                color = Color(0xFFFFCDD2), // Soft pink/red fill
                startAngle = startRadAngle.toFloat(),
                sweepAngle = sweepAngle.toFloat(),
                useCenter = true,
                topLeft = Offset(center.x - rOuter, center.y - rOuter),
                size = Size(rOuter * 2f, rOuter * 2f)
            )
        }
    }
    // Re-mask inner circles so fill stays inside rNakshatra..rOuter
    drawCircle(color = Color.White, radius = rNakshatra, center = center)
    radii.forEach { r ->
        drawCircle(color = Color.Black, radius = r, center = center, style = Stroke(width = 1.0f))
    }

    // Top 0° marker at North boundary line
    val top0Layout = textMeasurer.measure("0°", style = TextStyle(fontSize = 4.5.sp, color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold))
    drawText(top0Layout, topLeft = Offset(center.x - top0Layout.size.width / 2f, center.y - rDegree + 1f))

    // Exact degree labels for the 27 Nakshatra sectors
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
        val midAngleDeg = (angleDegStart + angleDegEnd) / 2.0
        val angleRad = Math.toRadians(midAngleDeg - 90.0)

        // Draw radial line for Nakshatra boundary in outer rings
        val startRad = Math.toRadians(angleDegStart - 90.0)
        val x1 = center.x + rLord * cos(startRad).toFloat()
        val y1 = center.y + rLord * sin(startRad).toFloat()
        val x2 = center.x + rDegree * cos(startRad).toFloat()
        val y2 = center.y + rDegree * sin(startRad).toFloat()
        drawLine(Color.Black, Offset(x1, y1), Offset(x2, y2), strokeWidth = 0.8f)

        // Outer Degree Text centered directly over Nakshatra sector midpoint
        val tx = center.x + ((rDegree + rOuter) / 2f) * cos(angleRad).toFloat()
        val ty = center.y + ((rDegree + rOuter) / 2f) * sin(angleRad).toFloat()
        val isGandantaBoundary = i == 0 || i == 8 || i == 9 || i == 17 || i == 18 || i == 26
        val degColor = if (isGandantaBoundary) Color(0xFFD32F2F) else Color(0xFF1976D2)
        val degLayout = textMeasurer.measure(degreeStrings[i], style = TextStyle(fontSize = 4.sp, color = degColor, fontWeight = FontWeight.Bold))

        rotate(degrees = midAngleDeg.toFloat(), pivot = Offset(tx, ty)) {
            drawText(degLayout, topLeft = Offset(tx - degLayout.size.width / 2f, ty - degLayout.size.height / 2f))
        }

        // Nakshatra Name
        val lx = center.x + ((rNakshatra + rOuter) / 2f) * cos(angleRad).toFloat()
        val ly = center.y + ((rNakshatra + rOuter) / 2f) * sin(angleRad).toFloat()
        val nakColor = if (gandantaIndices.contains(i)) Color(0xFFD32F2F) else Color(0xFF1976D2)
        val sectorArcWidth = ((rNakshatra + rOuter) / 2f) * Math.toRadians(360.0 / 27.0).toFloat() * 0.88f

        var fontSizeSp = 6.0f
        var textLayout = textMeasurer.measure(
            nakshatras[i % nakshatras.size],
            style = TextStyle(fontSize = fontSizeSp.sp, color = nakColor, fontWeight = FontWeight.Bold)
        )
        while (textLayout.size.width > sectorArcWidth && fontSizeSp > 3.0f) {
            fontSizeSp -= 0.4f
            textLayout = textMeasurer.measure(
                nakshatras[i % nakshatras.size],
                style = TextStyle(fontSize = fontSizeSp.sp, color = nakColor, fontWeight = FontWeight.Bold)
            )
        }

        rotate(degrees = midAngleDeg.toFloat(), pivot = Offset(lx, ly)) {
            drawText(textLayout, topLeft = Offset(lx - textLayout.size.width / 2f, ly - textLayout.size.height / 2f))
        }

        // Padas (4 subdivisions per Nakshatra CLOCKWISE - Blue numbers)
        for (p in 0 until 4) {
            val pAngle = angleDegStart + p * (360.0 / 108.0) + (360.0 / 216.0)
            val pRad = Math.toRadians(pAngle - 90.0)
            val px = center.x + ((rPad + rNakshatra) / 2f) * cos(pRad).toFloat()
            val py = center.y + ((rPad + rNakshatra) / 2f) * sin(pRad).toFloat()
            val padLayout = textMeasurer.measure("${p + 1}", style = TextStyle(fontSize = 5.sp, color = Color(0xFF1976D2), fontWeight = FontWeight.Bold))

            rotate(degrees = pAngle.toFloat(), pivot = Offset(px, py)) {
                drawText(padLayout, topLeft = Offset(px - padLayout.size.width / 2f, py - padLayout.size.height / 2f))
            }
        }

        // Lord name (Auto-shrink font size to fit sector width)
        val lox = center.x + ((rLord + rPad) / 2f) * cos(angleRad).toFloat()
        val loy = center.y + ((rLord + rPad) / 2f) * sin(angleRad).toFloat()
        val lordColor = if (gandantaIndices.contains(i)) Color(0xFF1976D2) else Color(0xFFD32F2F)
        val lordArcWidth = ((rLord + rPad) / 2f) * Math.toRadians(360.0 / 27.0).toFloat() * 0.88f

        var lordFontSizeSp = 5.0f
        var lordLayout = textMeasurer.measure(nakshatraLords[i], style = TextStyle(fontSize = lordFontSizeSp.sp, color = lordColor, fontWeight = FontWeight.Bold))
        while (lordLayout.size.width > lordArcWidth && lordFontSizeSp > 2.8f) {
            lordFontSizeSp -= 0.3f
            lordLayout = textMeasurer.measure(nakshatraLords[i], style = TextStyle(fontSize = lordFontSizeSp.sp, color = lordColor, fontWeight = FontWeight.Bold))
        }

        rotate(degrees = midAngleDeg.toFloat(), pivot = Offset(lox, loy)) {
            drawText(lordLayout, topLeft = Offset(lox - lordLayout.size.width / 2f, loy - lordLayout.size.height / 2f))
        }
    }

    // 2. Rashis (12 sectors CLOCKWISE, 30 degrees each)
    val purpleLineColor = Color(0xFF8E24AA)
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
        val angleDeg = i * 30.0
        val startRad = Math.toRadians(angleDeg - 90.0)
        val x1 = center.x + rInner * cos(startRad).toFloat()
        val y1 = center.y + rInner * sin(startRad).toFloat()
        val x2 = center.x + rLord * cos(startRad).toFloat()
        val y2 = center.y + rLord * sin(startRad).toFloat()

        drawLine(purpleLineColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.8f)

        val midRasiDeg = angleDeg + 15.0
        val rAngleRad = Math.toRadians(midRasiDeg - 90.0)
        val rx = center.x + ((rRasi + rLord) / 2f) * cos(rAngleRad).toFloat()
        val ry = center.y + ((rRasi + rLord) / 2f) * sin(rAngleRad).toFloat()

        val rasiArcWidth = ((rRasi + rLord) / 2f) * Math.toRadians(30.0).toFloat() * 0.88f
        var rasiFontSizeSp = 7.5f // Decreased base font size for Rasi names
        var rasiLayout = textMeasurer.measure(rasis[i], style = TextStyle(fontSize = rasiFontSizeSp.sp, color = Color.Black, fontWeight = FontWeight.Bold))
        while (rasiLayout.size.width > rasiArcWidth && rasiFontSizeSp > 4.5f) {
            rasiFontSizeSp -= 0.5f
            rasiLayout = textMeasurer.measure(rasis[i], style = TextStyle(fontSize = rasiFontSizeSp.sp, color = Color.Black, fontWeight = FontWeight.Bold))
        }

        rotate(degrees = midRasiDeg.toFloat(), pivot = Offset(rx, ry)) {
            drawText(rasiLayout, topLeft = Offset(rx - rasiLayout.size.width / 2f, ry - rasiLayout.size.height / 2f))
        }
    }

    // 3. Center Core (Earth at center, Sun orbiting on inner ring)
    drawCircle(color = Color(0xFF1E88E5), radius = rInner * 0.45f, center = center)
    drawCircle(color = Color(0xFF43A047), radius = rInner * 0.28f, center = Offset(center.x - 4f, center.y - 3f))
    drawCircle(color = Color.Black, radius = rInner * 0.45f, center = center, style = Stroke(width = 1f))

    val earthLayout = textMeasurer.measure(context.getString(R.string.label_earth), style = TextStyle(fontSize = 7.sp, color = Color.White, fontWeight = FontWeight.Bold))
    drawText(earthLayout, topLeft = Offset(center.x - earthLayout.size.width / 2f, center.y - earthLayout.size.height / 2f))

    // Sun orbiting on inner ring
    val sunAngleRad = Math.toRadians(45.0) // CLOCKWISE
    val sunDist = rInner * 0.75f
    val sunX = center.x + sunDist * cos(sunAngleRad).toFloat()
    val sunY = center.y + sunDist * sin(sunAngleRad).toFloat()
    drawCircle(color = Color(0xFFFF8F00), radius = 10f, center = Offset(sunX, sunY))
    val sunText = textMeasurer.measure(context.getString(R.string.planet_sun), style = TextStyle(fontSize = 6.sp, color = Color.Black, fontWeight = FontWeight.Bold))
    drawText(sunText, topLeft = Offset(sunX - sunText.size.width / 2f, sunY + 12f))
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
fun VedicZodiacWheelPreview() {
    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Vedic Zodiac Wheel (Surya Siddhanta Model)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))
        VedicZodiacWheelCanvas(planetaryPositions = emptyMap())
    }
}
