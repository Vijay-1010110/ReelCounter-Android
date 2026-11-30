package com.reelcounter.app.platform.tracking

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.reelcounter.app.domain.detection.DeviceCapabilityInfo
import com.reelcounter.app.domain.detection.DeviceHardwareSpecs
import com.reelcounter.app.domain.detection.DevicePerformanceClassifier

/**
 * Reads physical brand, model, SoC, CPU core count, and RAM from Android OS
 * and delegates tier classification to [DevicePerformanceClassifier].
 */
object DeviceHardwareReader {

    fun inspect(context: Context): DeviceCapabilityInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val totalRam = try {
            am?.getMemoryInfo(memInfo)
            memInfo.totalMem
        } catch (_: Throwable) {
            0L
        }
        val lowRam = try {
            am?.isLowRamDevice == true
        } catch (_: Throwable) {
            false
        }
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty()
        } else {
            ""
        }

        return DevicePerformanceClassifier.classify(
            DeviceHardwareSpecs(
                brand = Build.BRAND.orEmpty(),
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                hardware = Build.HARDWARE.orEmpty(),
                socModel = socModel,
                totalRamBytes = totalRam,
                cpuCores = Runtime.getRuntime().availableProcessors(),
                isLowRamDevice = lowRam
            )
        )
    }
}
