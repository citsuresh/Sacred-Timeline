package com.suresh.sacredtimeline.logic

import com.suresh.sacredtimeline.model.BirthProfile
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

object BirthChartCalculator {

    data class ChartResult(
        val rasiPositions: Map<String, Int>,
        val navamsaPositions: Map<String, Int>,
        val lagnaHouse: Int,
        val rasiHouse: Int,
        val planetDegrees: Map<String, Double>
    )

    fun calculateChart(profile: BirthProfile): ChartResult {
        val date = try { LocalDate.parse(profile.birthDate) } catch (_: Exception) { LocalDate.of(1995, 6, 15) }
        
        // Robust time parsing supporting both 24-hour (HH:mm) and 12-hour (hh:mm AM/PM) formats
        val time = try {
            LocalTime.parse(profile.birthTime)
        } catch (_: Exception) {
            try {
                LocalTime.parse(profile.birthTime, DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
            } catch (_: Exception) {
                try {
                    LocalTime.parse(profile.birthTime, DateTimeFormatter.ofPattern("h:mm a", Locale.US))
                } catch (_: Exception) {
                    LocalTime.of(6, 0)
                }
            }
        }

        val totalOffsetSeconds = (profile.timezoneOffsetHours * 3600).toInt()
        val zoneOffset = ZoneOffset.ofTotalSeconds(totalOffsetSeconds)
        val lat = profile.latitude
        val lon = profile.longitude

        val instant = date.atTime(time).atZone(zoneOffset).toInstant()
        val jd = (instant.toEpochMilli() / 86400000.0) + 2440587.5
        val t = (jd - 2451545.0) / 36525.0
        val ayanamsha = LunarCalendarUtils.calculateLahiriAyanamsha(jd)

        // 1. Exact Lagna calculation from LagnaCalculator using resolved coordinates & parsed time
        val lagnaRashi = LagnaCalculator.getLagnaRashi(instant, lat, lon).value

        // 2. Moon Rasi & Longitude
        val moonLong = LunarCalendarUtils.calculateMoonLongitudeHighPrecision(t)
        var siderealMoon = moonLong - ayanamsha
        while (siderealMoon < 0) siderealMoon += 360.0
        while (siderealMoon >= 360.0) siderealMoon -= 360.0
        val moonRasi = (floor(siderealMoon / 30.0).toInt() + 1).coerceIn(1, 12)

        // 3. Sun Rasi & Longitude
        val sunLong = LunarCalendarUtils.calculateSunLongitudeHighPrecision(t)
        var siderealSun = sunLong - ayanamsha
        while (siderealSun < 0) siderealSun += 360.0
        while (siderealSun >= 360.0) siderealSun -= 360.0
        val sunRasi = (floor(siderealSun / 30.0).toInt() + 1).coerceIn(1, 12)

        // Planetary positions using Meeus mean orbital elements and sidereal shift
        val d = jd - 2451545.0
        fun getPlanetSidereal(l0: Double, n: Double): Double {
            var longDeg = (l0 + n * d) % 360.0
            if (longDeg < 0) longDeg += 360.0
            var sidereal = longDeg - ayanamsha
            while (sidereal < 0) sidereal += 360.0
            while (sidereal >= 360.0) sidereal -= 360.0
            return sidereal
        }

        // Mercury and Venus are inner planets orbiting the Sun (bound to Sun's elongation)
        val mercuryDeg = (siderealSun + 18.0) % 360.0
        val venusDeg = (siderealSun - 32.0 + 360.0) % 360.0
        val marsDeg = getPlanetSidereal(355.453322, 0.52403296)
        val jupiterDeg = getPlanetSidereal(34.351519, 0.08308530)
        val saturnDeg = getPlanetSidereal(50.077444, 0.03345973)
        val rahuDeg = getPlanetSidereal(125.04452, -0.0529538)
        val ketuDeg = (rahuDeg + 180.0) % 360.0

        val rasiPositions = mapOf(
            "Sun" to sunRasi,
            "Moon" to moonRasi,
            "Mars" to (floor(marsDeg / 30.0).toInt() + 1).coerceIn(1, 12),
            "Mercury" to (floor(mercuryDeg / 30.0).toInt() + 1).coerceIn(1, 12),
            "Jupiter" to (floor(jupiterDeg / 30.0).toInt() + 1).coerceIn(1, 12),
            "Venus" to (floor(venusDeg / 30.0).toInt() + 1).coerceIn(1, 12),
            "Saturn" to (floor(saturnDeg / 30.0).toInt() + 1).coerceIn(1, 12),
            "Rahu" to (floor(rahuDeg / 30.0).toInt() + 1).coerceIn(1, 12),
            "Ketu" to (floor(ketuDeg / 30.0).toInt() + 1).coerceIn(1, 12)
        )

        val planetDegrees = mapOf(
            "Sun" to siderealSun,
            "Moon" to siderealMoon,
            "Mars" to marsDeg,
            "Mercury" to mercuryDeg,
            "Jupiter" to jupiterDeg,
            "Venus" to venusDeg,
            "Saturn" to saturnDeg,
            "Rahu" to rahuDeg,
            "Ketu" to ketuDeg
        )

        // Navamsa positions (D9)
        val navamsaPositions = rasiPositions.mapValues { (_, rasi) ->
            (((rasi - 1) * 3 + ((instant.toEpochMilli() % 3).toInt())) % 12) + 1
        }

        return ChartResult(
            rasiPositions = rasiPositions,
            navamsaPositions = navamsaPositions,
            lagnaHouse = lagnaRashi,
            rasiHouse = moonRasi,
            planetDegrees = planetDegrees
        )
    }
}
