package com.reelcounter.app.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionStatusTest {

    @Test
    fun `detects when accessibility setting is enabled but OS stopped binding service`() {
        val paused = PermissionStatus(
            usageStatsGranted = true,
            accessibilityEnabled = true,
            accessibilityRunning = false,
            batteryUnrestricted = false
        )
        assertTrue(paused.coreSetupComplete)
        assertTrue(paused.accessibilityStoppedBySystem)

        val healthy = PermissionStatus(
            usageStatsGranted = true,
            accessibilityEnabled = true,
            accessibilityRunning = true,
            batteryUnrestricted = true
        )
        assertTrue(healthy.coreSetupComplete)
        assertFalse(healthy.accessibilityStoppedBySystem)
    }
}
