package com.reelcounter.app.domain.detection

import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevicePerformanceClassifierTest {

    @Test
    fun midToFlagshipDeviceDefaultsToBloomEnabled() {
        val vivoSpecs = DeviceHardwareSpecs(
            brand = "vivo",
            manufacturer = "vivo",
            model = "V2111",
            hardware = "qcom",
            socModel = "SM7325",
            totalRamBytes = 7_600_000_000L,
            cpuCores = 8,
            isLowRamDevice = false
        )
        val result = DevicePerformanceClassifier.classify(vivoSpecs)
        assertEquals(DeviceTier.MID_TO_FLAGSHIP, result.tier)
        assertFalse(result.defaultOptimizedRenderMode)
        assertEquals(8, result.approxRamGb)

        val pixelSpecs = DeviceHardwareSpecs(
            brand = "Google",
            manufacturer = "Google",
            model = "Pixel 8",
            socModel = "Tensor G3",
            totalRamBytes = 7_800_000_000L,
            cpuCores = 9
        )
        val pixel = DevicePerformanceClassifier.classify(pixelSpecs)
        assertEquals(DeviceTier.MID_TO_FLAGSHIP, pixel.tier)
        assertFalse(pixel.defaultOptimizedRenderMode)
    }

    @Test
    fun entryAndLowRamDevicesDefaultToLowBatteryRenderMode() {
        val entrySpecs = DeviceHardwareSpecs(
            brand = "Generic",
            manufacturer = "Generic",
            model = "Budget A1",
            hardware = "mt6761",
            totalRamBytes = 3_800_000_000L,
            cpuCores = 4,
            isLowRamDevice = false
        )
        val entry = DevicePerformanceClassifier.classify(entrySpecs)
        assertEquals(DeviceTier.ENTRY, entry.tier)
        assertTrue(entry.defaultOptimizedRenderMode)

        val lowRamFlagshipName = DeviceHardwareSpecs(
            brand = "Google",
            manufacturer = "Google",
            model = "Pixel 8 Go",
            totalRamBytes = 8_000_000_000L,
            cpuCores = 8,
            isLowRamDevice = true
        )
        val lowRam = DevicePerformanceClassifier.classify(lowRamFlagshipName)
        assertEquals(DeviceTier.ENTRY, lowRam.tier)
        assertTrue(lowRam.defaultOptimizedRenderMode)
    }

    @Test
    fun osBatterySaverForcesOptimizedRenderEvenWhenManualBloomEnabled() {
        val prefsWithBloom = WatcherAppearancePrefs(
            optimizedMode = false,
            userOverrodeRenderMode = true
        )
        assertFalse(prefsWithBloom.effectiveOptimized(osBatterySaverActive = false))
        assertTrue(prefsWithBloom.effectiveOptimized(osBatterySaverActive = true))
    }
}
