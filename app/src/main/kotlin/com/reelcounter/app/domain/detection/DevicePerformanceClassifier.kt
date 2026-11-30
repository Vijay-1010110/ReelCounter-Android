package com.reelcounter.app.domain.detection

import kotlin.math.roundToInt

enum class DeviceTier(val id: String, val label: String) {
    ENTRY("entry", "Entry"),
    MID_TO_FLAGSHIP("mid_to_flagship", "Mid-to-Flagship")
}

data class DeviceHardwareSpecs(
    val brand: String,
    val manufacturer: String,
    val model: String,
    val hardware: String = "",
    val socModel: String = "",
    val totalRamBytes: Long = 0L,
    val cpuCores: Int = 4,
    val isLowRamDevice: Boolean = false
)

data class DeviceCapabilityInfo(
    val displayLabel: String,
    val approxRamGb: Int,
    val tier: DeviceTier
) {
    val defaultOptimizedRenderMode: Boolean
        get() = tier == DeviceTier.ENTRY
}

/**
 * Pure Kotlin hardware/brand/model capability classifier.
 * Mid-to-flagship devices default to Bloom & full motion rendering (when OS Battery Saver is off);
 * entry/low-RAM devices default to Low-Battery flat rendering automatically.
 */
object DevicePerformanceClassifier {

    private val flagshipOrMidSocTokens = listOf(
        "sm8", "sdm8", "sm7", "sdm7", "sm64", "sm63",
        "snapdragon 8", "snapdragon 7",
        "tensor", "gs101", "gs201", "zuma",
        "s5e99", "s5e88", "exynos 2", "exynos 13", "exynos 14",
        "mt68", "mt69", "dimensity 7", "dimensity 8", "dimensity 9"
    )

    private val flagshipOrMidModelHints = listOf(
        "pixel 6", "pixel 7", "pixel 8", "pixel 9", "pixel 10",
        "sm-s9", "sm-g99", "sm-f9", "sm-f7", "sm-a5", "sm-a7", "sm-m5",
        "oneplus", "cph24", "cph25", "cph26", "ne22", "le21",
        "xiaomi 1", "poco f", "poco x", "redmi note 1",
        "iqoo", "nothing", "rog", "motorola edge", "razr"
    )

    private val knownEntryTokens = listOf(
        "android go", "go edition", "mt673", "mt6761", "mt6762", "sc98", "sp98"
    )

    fun classify(specs: DeviceHardwareSpecs): DeviceCapabilityInfo {
        val approxGb = if (specs.totalRamBytes > 0L) {
            (specs.totalRamBytes.toDouble() / 1_000_000_000.0).roundToInt().coerceAtLeast(1)
        } else {
            0
        }
        val combinedSignature = listOf(
            specs.brand,
            specs.manufacturer,
            specs.model,
            specs.hardware,
            specs.socModel
        ).joinToString(" ").lowercase()

        val brandModel = buildString {
            val b = specs.brand.trim()
            val m = specs.model.trim()
            if (b.isNotEmpty() && !m.lowercase().startsWith(b.lowercase())) {
                append(b)
                if (m.isNotEmpty()) append(' ')
            }
            append(m.ifEmpty { specs.manufacturer.ifEmpty { "Android Device" } })
        }

        val isKnownEntry = specs.isLowRamDevice ||
            knownEntryTokens.any { combinedSignature.contains(it) } ||
            (specs.totalRamBytes in 1L until 4_800_000_000L) // <= 4 GB tier (~3.6-4.2 GB usable)

        val isMidOrFlagship = !isKnownEntry && (
            specs.totalRamBytes >= 4_800_000_000L && specs.cpuCores >= 6 ||
                flagshipOrMidSocTokens.any { combinedSignature.contains(it) } ||
                flagshipOrMidModelHints.any { combinedSignature.contains(it) }
            )

        val tier = if (isMidOrFlagship) DeviceTier.MID_TO_FLAGSHIP else DeviceTier.ENTRY
        return DeviceCapabilityInfo(
            displayLabel = brandModel,
            approxRamGb = approxGb,
            tier = tier
        )
    }
}
