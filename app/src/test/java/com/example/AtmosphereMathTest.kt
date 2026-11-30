package com.example

import com.example.data.PreferencesRepository
import com.example.simulation.AtmosphereMath
import com.example.simulation.GullState
import com.example.simulation.LighthouseStyle
import com.example.simulation.SeaState
import com.example.simulation.ShipState
import com.example.simulation.SunsetMode
import com.example.simulation.SunsetPalettes
import com.example.simulation.SunsetVariantId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AtmosphereMathTest {

    @Test
    fun solarElevationIsPositiveAtNoonInSummer() {
        val sp = AtmosphereMath.solar(h = 12.0, lat = 55.75, doy = 172)
        assertTrue("Expected positive solar elevation at summer noon", sp.el > 0.8)
    }

    @Test
    fun sunTimesOrdersSunriseBeforeSunset() {
        val st = AtmosphereMath.sunTimes(lat = 55.75, doy = 172)
        assertTrue(st.sunriseHours in 2.0..8.0)
        assertTrue(st.sunsetHours in 16.0..23.0)
        assertTrue(st.sunriseHours < st.sunsetHours)
    }

    @Test
    fun makeNrmProducesValidRgba256x256Texture() {
        val nrm = AtmosphereMath.makeNrm()
        assertEquals(256 * 256 * 4, nrm.size)
        val hasVariation = nrm.indices.any { idx -> idx % 4 == 2 && (nrm[idx].toInt() and 0xFF) != 0 }
        assertTrue("Foam channel should contain non-zero values", hasVariation)
    }

    @Test
    fun bakeLutPopulatesOpaqueRgbaRows() {
        val out = ByteArray(AtmosphereMath.LW * AtmosphereMath.LH * 4)
        val sd = doubleArrayOf(0.0, 0.5, 0.866)
        for (j in 0 until AtmosphereMath.LH) {
            AtmosphereMath.bakeRow(sd, 0.9, out, j)
        }
        for (i in 0 until AtmosphereMath.LW * AtmosphereMath.LH) {
            assertEquals(255, out[i * 4 + 3].toInt() and 0xFF)
        }
    }

    @Test
    fun frameParamsCalculatesRainbowAndLighting() {
        val state = SeaState(t = 17.5, lat = 55.75, doy = 172, rain = 0.2, cloud = 0.4, wind = 0.3)
        val params = AtmosphereMath.frameParams(state, 1_700_000_000_000L)
        assertTrue(params.bow >= 0.0)
        assertEquals(3, params.sun.size)
        assertEquals(3, params.obj.size)
    }

    @Test
    fun gullAndShipStepAdvancePosition() {
        val gull = GullState.spawn()
        val x0 = gull.x
        val z0 = gull.z
        gull.step(0.1)
        assertTrue(gull.x != x0 || gull.z != z0)

        val ship = ShipState.spawn(near = true, fast = true)
        val sx0 = ship.x
        val sz0 = ship.z
        ship.step(0.5)
        assertTrue(ship.x != sx0 || ship.z != sz0)
    }

    @Test
    fun sunsetPalettesResolveAutoAndManualModes() {
        val clearAuto = SeaState(sunsetMode = SunsetMode.AUTO, cloud = 0.08, fog = 0.0)
        assertEquals(SunsetVariantId.GOLDEN, SunsetPalettes.resolve(clearAuto).id)

        val stormAuto = SeaState(sunsetMode = SunsetMode.AUTO, cloud = 0.85, storm = 0.7)
        assertEquals(SunsetVariantId.CRIMSON, SunsetPalettes.resolve(stormAuto).id)

        val manual = SeaState(sunsetMode = SunsetMode.VIOLET)
        assertEquals(SunsetVariantId.VIOLET, SunsetPalettes.resolve(manual).id)
    }

    @Test
    fun scenicMoonPlacesMoonAboveHorizonAtNight() {
        val view = AtmosphereMath.computeCameraViewParams(
            t = 23.4,
            lat = 55.75,
            doy = 225,
            camEff = 263.0,
            windDir = 48.0,
            nowMs = 1_700_000_000_000L,
            scenicMoon = true,
            autoMode = false,
        )
        assertTrue("Scenic moon should remain visible above horizon", view.moon[1] > 0.1)
    }

    @Test
    fun sunsetTargetsKeepSunSlightlyAboveWater() {
        val hAbove = AtmosphereMath.findSunsetAboveWaterHour(lat = 55.75, doy = 172)
        val elAboveDeg = AtmosphereMath.solar(hAbove, 55.75, 172).el / AtmosphereMath.D
        assertTrue("Expected sunset hour sun elevation near 2.2 deg, got $elAboveDeg", elAboveDeg in 1.2..3.5)

        val win = AtmosphereMath.findSunsetSymphonyWindow(lat = 55.75, doy = 172)
        val elStartDeg = AtmosphereMath.solar(win.startHour, 55.75, 172).el / AtmosphereMath.D
        val elEndDeg = AtmosphereMath.solar(win.endHour, 55.75, 172).el / AtmosphereMath.D
        assertTrue("Expected symphony start elevation <= 3.6 deg, got $elStartDeg", elStartDeg in 2.0..3.6)
        assertTrue("Expected symphony end elevation near 0.6 deg, got $elEndDeg", elEndDeg <= 1.0)
    }

    @Test
    fun lighthouseStyleDefaultsToCottageAndRoundTripsSnapshot() {
        val state = SeaState()
        assertEquals(LighthouseStyle.COTTAGE, state.lhStyle)

        val striped = state.copy(lhStyle = LighthouseStyle.STRIPED)
        val encoded = PreferencesRepository.encodeStateSnapshot(striped)
        val restored = PreferencesRepository.applyStateSnapshot(state, encoded)
        assertEquals(LighthouseStyle.STRIPED, restored.lhStyle)
    }
}
