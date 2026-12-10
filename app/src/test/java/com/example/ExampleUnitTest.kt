package com.example

import com.example.data.GeoMath
import com.example.data.NavigationRepository
import com.example.model.ManeuverType
import com.example.model.SpeedUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun speedUnit_conversions_areAccurate() {
        assertEquals(36, SpeedUnit.KMH.convertSpeed(10f))
        assertEquals(22, SpeedUnit.MPH.convertSpeed(10f))
        assertEquals(0, SpeedUnit.KMH.convertSpeed(-1f))
    }

    @Test
    fun geoMath_bearingAndCardinal_areAccurate() {
        val bearingNorth = GeoMath.bearingDegrees(28.6000, 77.2000, 28.7000, 77.2000)
        assertTrue(bearingNorth < 2f || bearingNorth > 358f)
        assertEquals("N", GeoMath.cardinalDirection(bearingNorth))

        val bearingEast = GeoMath.bearingDegrees(0.0, 0.0, 0.0, 1.0)
        assertTrue(bearingEast in 89f..91f)
        assertEquals("E", GeoMath.cardinalDirection(bearingEast))
    }

    @Test
    fun osrmManeuver_mapping_coversKeyTurns() {
        assertEquals(ManeuverType.TURN_LEFT, NavigationRepository.mapOsrmManeuver("turn", "left"))
        assertEquals(ManeuverType.ROUNDABOUT, NavigationRepository.mapOsrmManeuver("roundabout", "right"))
        assertEquals(ManeuverType.ARRIVE, NavigationRepository.mapOsrmManeuver("arrive", "straight"))
    }
}
