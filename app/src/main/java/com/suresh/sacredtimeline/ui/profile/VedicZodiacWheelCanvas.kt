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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VedicZodiacWheelCanvas(
    planetaryPositions: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(440.dp)
            .background(Color.White, MaterialTheme.shapes.medium)
            .border(1.dp, Color.Black, MaterialTheme.shapes.medium)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawVedicZodiacWheel(textMeasurer, planetaryPositions)
        }
    }
}

private fun DrawScope.drawVedicZodiacWheel(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    planetaryPositions: Map<String, Int>
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.49f

    // Radii: Narrower outer degree ring (rOuter closer to rDegree), expanded inner circles for more space
    val rDegree = maxRadius
    val rOuter = maxRadius * 0.96f // Narrow outer degree channel
    val rNakshatra = maxRadius * 0.86f // Expanded
    val rPad = maxRadius * 0.74f      // Expanded
    val rLord = maxRadius * 0.62f     // Expanded
    val rRasi = maxRadius * 0.48f     // Expanded
    val rInner = maxRadius * 0.26f    // Expanded

    // Draw Concentric Circles
    val radii = listOf(rDegree, rOuter, rNakshatra, rPad, rLord, rRasi, rInner)
    radii.forEach { r ->
        drawCircle(color = Color.Black, radius = r, center = center, style = Stroke(width = 1.0f))
    }

    // List of Gandanta Nakshatra indices (0=Ashwani, 8=Ashlesha, 9=Magha, 17=Jyeshtha, 18=Mula, 26=Revati)
    val gandantaIndices = setOf(0, 8, 9, 17, 18, 26)

    // 0. Gandanta Red Hatched / Translucent Fill in Outer Nakshatra Ring
    for (i in 0 until 27) {
        if (gandantaIndices.contains(i)) {
            val angleDegStart = i * (360.0 / 27.0)
            val sweepAngle = 360.0 / 27.0
            val startRadAngle = -angleDegStart - 90.0 - sweepAngle // CLOCKWISE

            drawArc(
                color = Color(0xFFFFCDD2), // Soft pink/red fill matching reference image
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
    val top0Layout = textMeasurer.measure("0°", style = TextStyle(fontSize = 5.sp, color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold))
    drawText(top0Layout, topLeft = Offset(center.x - top0Layout.size.width / 2f, center.y - rDegree + 1f))

    // Exact degree labels for the 27 Nakshatra sectors (ending degree of each sector)
    val degreeStrings = listOf(
        "13°-20'", "26°-40'", "40°", "53°-20'", "66°-40'", "80°", "93°-20'", "106°-40'", "120°",
        "133°-20'", "146°-40'", "160°", "173°-20'", "186°-40'", "200°", "213°-20'", "226°-40'", "240°",
        "253°-20'", "266°-40'", "280°", "293°-20'", "306°-40'", "320°", "333°-20'", "346°-40'", "360°"
    )

    val nakshatras = listOf(
        "Ashwani", "Bharani", "Kritika", "Rohini", "Mrigasira", "Aridra", "Punarvasu", "Pushya", "Ashlesha",
        "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashada", "Uttara Ashada", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    )
    val nakshatraLords = listOf(
        "Ketu", "Budh", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Sani", "Venus",
        "Ketu", "Budh", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Sani", "Venus",
        "Ketu", "Budh", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Sani", "Venus"
    )

    for (i in 0 until 27) {
        val angleDegStart = i * (360.0 / 27.0)
        val angleDegEnd = (i + 1) * (360.0 / 27.0)
        val midAngleDeg = (angleDegStart + angleDegEnd) / 2.0
        val angleRad = Math.toRadians(midAngleDeg - 90.0)

        // Draw radial line for Nakshatra boundary in outer rings (from rLord to rOuter)
        val startRad = Math.toRadians(angleDegStart - 90.0)
        val x1 = center.x + rLord * cos(startRad).toFloat()
        val y1 = center.y + rLord * sin(startRad).toFloat()
        val x2 = center.x + rDegree * cos(startRad).toFloat()
        val y2 = center.y + rDegree * sin(startRad).toFloat()
        drawLine(Color.Black, Offset(x1, y1), Offset(x2, y2), strokeWidth = 0.8f)

        // Outer Degree Text centered directly over Nakshatra sector midpoint in thin degree ring
        val tx = center.x + ((rDegree + rOuter) / 2f) * cos(angleRad).toFloat()
        val ty = center.y + ((rDegree + rOuter) / 2f) * sin(angleRad).toFloat()
        val isGandantaBoundary = i == 0 || i == 8 || i == 9 || i == 17 || i == 18 || i == 26
        val degColor = if (isGandantaBoundary) Color(0xFFD32F2F) else Color(0xFF1976D2)
        val degLayout = textMeasurer.measure(degreeStrings[i], style = TextStyle(fontSize = 3.8.sp, color = degColor, fontWeight = FontWeight.Bold))

        var degRot = midAngleDeg.toFloat()
        if (degRot > 90f && degRot < 270f) degRot += 180f

        rotate(degrees = degRot, pivot = Offset(tx, ty)) {
            drawText(degLayout, topLeft = Offset(tx - degLayout.size.width / 2f, ty - degLayout.size.height / 2f))
        }

        // Nakshatra Name (Center-aligned with degree text)
        val lx = center.x + ((rNakshatra + rOuter) / 2f) * cos(angleRad).toFloat()
        val ly = center.y + ((rNakshatra + rOuter) / 2f) * sin(angleRad).toFloat()
        val nakColor = if (gandantaIndices.contains(i)) Color(0xFFD32F2F) else Color(0xFF1976D2)
        val textLayout = textMeasurer.measure(nakshatras[i % nakshatras.size], style = TextStyle(fontSize = 6.sp, color = nakColor, fontWeight = FontWeight.Bold))

        var textRot = midAngleDeg.toFloat()
        if (textRot > 90f && textRot < 270f) textRot += 180f

        rotate(degrees = textRot, pivot = Offset(lx, ly)) {
            drawText(textLayout, topLeft = Offset(lx - textLayout.size.width / 2f, ly - textLayout.size.height / 2f))
        }

        // Padas (4 subdivisions per Nakshatra CLOCKWISE - Blue numbers)
        for (p in 0 until 4) {
            val pAngle = angleDegStart + p * (360.0 / 108.0) + (360.0 / 216.0)
            val pRad = Math.toRadians(pAngle - 90.0)
            val px = center.x + ((rPad + rNakshatra) / 2f) * cos(pRad).toFloat()
            val py = center.y + ((rPad + rNakshatra) / 2f) * sin(pRad).toFloat()
            val padLayout = textMeasurer.measure("${p + 1}", style = TextStyle(fontSize = 5.sp, color = Color(0xFF1976D2), fontWeight = FontWeight.Bold))

            var padRot = pAngle.toFloat()
            if (padRot > 90f && padRot < 270f) padRot += 180f
            rotate(degrees = padRot, pivot = Offset(px, py)) {
                drawText(padLayout, topLeft = Offset(px - padLayout.size.width / 2f, py - padLayout.size.height / 2f))
            }
        }

        // Lord name
        val lox = center.x + ((rLord + rPad) / 2f) * cos(angleRad).toFloat()
        val loy = center.y + ((rLord + rPad) / 2f) * sin(angleRad).toFloat()
        val lordColor = if (gandantaIndices.contains(i)) Color(0xFF1976D2) else Color(0xFFD32F2F)
        val lordLayout = textMeasurer.measure(nakshatraLords[i], style = TextStyle(fontSize = 5.sp, color = lordColor, fontWeight = FontWeight.Bold))

        var lordRot = midAngleDeg.toFloat()
        if (lordRot > 90f && lordRot < 270f) lordRot += 180f
        rotate(degrees = lordRot, pivot = Offset(lox, loy)) {
            drawText(lordLayout, topLeft = Offset(lox - lordLayout.size.width / 2f, loy - lordLayout.size.height / 2f))
        }
    }

    // 2. Rashis (12 sectors CLOCKWISE, 30 degrees each)
    val purpleLineColor = Color(0xFF8E24AA)
    val rasis = listOf("Mesha", "Virshabha", "Mithuna", "Kataka", "Simha", "Kanya", "Tula", "Vrischika", "Dhanu", "Makara", "Kumbaha", "Meena")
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
        val rasiLayout = textMeasurer.measure(rasis[i], style = TextStyle(fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.Bold))

        var rasiRot = midRasiDeg.toFloat()
        if (rasiRot > 90f && rasiRot < 270f) rasiRot += 180f
        rotate(degrees = rasiRot, pivot = Offset(rx, ry)) {
            drawText(rasiLayout, topLeft = Offset(rx - rasiLayout.size.width / 2f, ry - rasiLayout.size.height / 2f))
        }
    }

    // 3. Center Core (Earth at center, Sun orbiting on inner ring)
    drawCircle(color = Color(0xFF1E88E5), radius = rInner * 0.45f, center = center)
    drawCircle(color = Color(0xFF43A047), radius = rInner * 0.28f, center = Offset(center.x - 4f, center.y - 3f))
    drawCircle(color = Color.Black, radius = rInner * 0.45f, center = center, style = Stroke(width = 1f))

    val earthLayout = textMeasurer.measure("Earth", style = TextStyle(fontSize = 7.sp, color = Color.White, fontWeight = FontWeight.Bold))
    drawText(earthLayout, topLeft = Offset(center.x - earthLayout.size.width / 2f, center.y - earthLayout.size.height / 2f))

    // Sun orbiting on inner ring
    val sunAngleRad = Math.toRadians(45.0) // CLOCKWISE
    val sunDist = rInner * 0.75f
    val sunX = center.x + sunDist * cos(sunAngleRad).toFloat()
    val sunY = center.y + sunDist * sin(sunAngleRad).toFloat()
    drawCircle(color = Color(0xFFFF8F00), radius = 10f, center = Offset(sunX, sunY))
    val sunText = textMeasurer.measure("Sun", style = TextStyle(fontSize = 6.sp, color = Color.Black, fontWeight = FontWeight.Bold))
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
