package com.reelcounter.app.data.prefs

import android.content.Context
import com.reelcounter.app.domain.detection.DeviceCapabilityInfo
import com.reelcounter.app.domain.model.AppThemeMode
import com.reelcounter.app.domain.model.AvatarBoyHair
import com.reelcounter.app.domain.model.AvatarFaceFeature
import com.reelcounter.app.domain.model.AvatarFaceShape
import com.reelcounter.app.domain.model.AvatarGirlHair
import com.reelcounter.app.domain.model.AvatarHairColor
import com.reelcounter.app.domain.model.AvatarSkinTone
import com.reelcounter.app.domain.model.IslandMetricDisplayMode
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.domain.model.WatcherAvatarConfig
import com.reelcounter.app.domain.model.WatcherSkinId
import com.reelcounter.app.platform.tracking.DeviceHardwareReader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WatcherPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val deviceCapability: DeviceCapabilityInfo = DeviceHardwareReader.inspect(context)
    private val _appearanceFlow = MutableStateFlow(load())
    val appearanceFlow: StateFlow<WatcherAppearancePrefs> = _appearanceFlow.asStateFlow()

    private fun load(): WatcherAppearancePrefs {
        val userOverrodeRender = prefs.getBoolean(KEY_USER_OVERRIDE_RENDER, false)
        val optimized = if (userOverrodeRender) {
            if (prefs.contains(KEY_OPTIMIZED_MODE)) {
                prefs.getBoolean(KEY_OPTIMIZED_MODE, deviceCapability.defaultOptimizedRenderMode)
            } else {
                prefs.getBoolean(KEY_OPTIMIZED_RENDER, deviceCapability.defaultOptimizedRenderMode)
            }
        } else {
            // Auto-configure based on hardware tier (Mid-to-Flagship -> Bloom ON / battery-saver render OFF)
            deviceCapability.defaultOptimizedRenderMode
        }
        val islandDefaultsV2 = prefs.getBoolean(KEY_ISLAND_DEFAULTS_V2, false)
        if (!islandDefaultsV2) {
            prefs.edit()
                .putBoolean(KEY_ISLAND_DEFAULTS_V2, true)
                .putString(KEY_ISLAND_TIME_MODE, IslandMetricDisplayMode.ACCUMULATED_TODAY.id)
                .putString(KEY_ISLAND_REEL_MODE, IslandMetricDisplayMode.ACCUMULATED_TODAY.id)
                .apply()
        }
        return WatcherAppearancePrefs(
            skinId = WatcherSkinId.fromId(prefs.getString(KEY_SKIN_ID, WatcherSkinId.BIG_EYES.id)),
            avatarConfig = WatcherAvatarConfig(
                skinTone = AvatarSkinTone.fromId(prefs.getString(KEY_SKIN_TONE, AvatarSkinTone.WARM.id)),
                hairColor = AvatarHairColor.fromId(prefs.getString(KEY_HAIR_COLOR, AvatarHairColor.CHARCOAL.id)),
                faceShape = AvatarFaceShape.fromId(prefs.getString(KEY_FACE_SHAPE, AvatarFaceShape.ROUND.id)),
                faceFeature = AvatarFaceFeature.fromId(prefs.getString(KEY_FACE_FEATURE, AvatarFaceFeature.NONE.id)),
                boyHair = AvatarBoyHair.fromId(prefs.getString(KEY_BOY_HAIR, AvatarBoyHair.SPIKY.id)),
                girlHair = AvatarGirlHair.fromId(prefs.getString(KEY_GIRL_HAIR, AvatarGirlHair.BOB.id))
            ),
            optimizedMode = optimized,
            userOverrodeRenderMode = userOverrodeRender,
            autoMatchActiveApp = prefs.getBoolean(KEY_AUTO_MATCH_APP, false),
            appSpecificSkins = decodeAppSkins(prefs.getString(KEY_APP_SPECIFIC_SKINS, null)),
            islandTimeMode = IslandMetricDisplayMode.fromId(
                prefs.getString(KEY_ISLAND_TIME_MODE, null),
                IslandMetricDisplayMode.ACCUMULATED_TODAY
            ),
            islandReelMode = IslandMetricDisplayMode.fromId(
                prefs.getString(KEY_ISLAND_REEL_MODE, null),
                IslandMetricDisplayMode.ACCUMULATED_TODAY
            ),
            themeMode = AppThemeMode.fromId(prefs.getString(KEY_THEME_MODE, AppThemeMode.CLEAN_LIGHT.id))
        )
    }

    fun update(appearance: WatcherAppearancePrefs) {
        prefs.edit()
            .putString(KEY_SKIN_ID, appearance.skinId.id)
            .putString(KEY_SKIN_TONE, appearance.avatarConfig.skinTone.id)
            .putString(KEY_HAIR_COLOR, appearance.avatarConfig.hairColor.id)
            .putString(KEY_FACE_SHAPE, appearance.avatarConfig.faceShape.id)
            .putString(KEY_FACE_FEATURE, appearance.avatarConfig.faceFeature.id)
            .putString(KEY_BOY_HAIR, appearance.avatarConfig.boyHair.id)
            .putString(KEY_GIRL_HAIR, appearance.avatarConfig.girlHair.id)
            .putBoolean(KEY_OPTIMIZED_MODE, appearance.optimizedMode)
            .putBoolean(KEY_OPTIMIZED_RENDER, appearance.optimizedMode)
            .putBoolean(KEY_USER_OVERRIDE_RENDER, appearance.userOverrodeRenderMode)
            .putBoolean(KEY_AUTO_MATCH_APP, appearance.autoMatchActiveApp)
            .putString(KEY_APP_SPECIFIC_SKINS, encodeAppSkins(appearance.appSpecificSkins))
            .putString(KEY_ISLAND_TIME_MODE, appearance.islandTimeMode.id)
            .putString(KEY_ISLAND_REEL_MODE, appearance.islandReelMode.id)
            .putString(KEY_THEME_MODE, appearance.themeMode.id)
            .apply()
        _appearanceFlow.value = appearance
    }

    private fun encodeAppSkins(map: Map<String, WatcherSkinId>): String =
        map.entries.joinToString(separator = ";") { "${it.key}=${it.value.id}" }

    private fun decodeAppSkins(raw: String?): Map<String, WatcherSkinId> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, WatcherSkinId>()
        for (entry in raw.split(';')) {
            val eqIdx = entry.indexOf('=')
            if (eqIdx <= 0 || eqIdx >= entry.length - 1) continue
            val pkg = entry.substring(0, eqIdx).trim()
            val skinIdStr = entry.substring(eqIdx + 1).trim()
            val skin = WatcherSkinId.entries.firstOrNull { it.id == skinIdStr } ?: continue
            if (pkg.isNotEmpty()) out[pkg] = skin
        }
        return out
    }

    data class LastExitSnapshot(
        val epochDay: Long,
        val exitMs: Long,
        val endOfDayMs: Long,
        val usageRatio: Float
    )

    fun getLastExitSnapshot(): LastExitSnapshot = LastExitSnapshot(
        epochDay = prefs.getLong(KEY_LAST_EXIT_DAY, -1L),
        exitMs = prefs.getLong(KEY_LAST_EXIT_MS, 0L),
        endOfDayMs = prefs.getLong(KEY_LAST_EXIT_EOD_MS, 0L),
        usageRatio = prefs.getFloat(KEY_LAST_EXIT_USAGE, 0f)
    )

    fun saveLastExitSnapshot(snapshot: LastExitSnapshot) {
        prefs.edit()
            .putLong(KEY_LAST_EXIT_DAY, snapshot.epochDay)
            .putLong(KEY_LAST_EXIT_MS, snapshot.exitMs)
            .putLong(KEY_LAST_EXIT_EOD_MS, snapshot.endOfDayMs)
            .putFloat(KEY_LAST_EXIT_USAGE, snapshot.usageRatio)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "reel_counter_watcher"
        private const val KEY_SKIN_ID = "skin_id"
        private const val KEY_SKIN_TONE = "avatar_skin_tone"
        private const val KEY_HAIR_COLOR = "avatar_hair_color"
        private const val KEY_FACE_SHAPE = "avatar_face_shape"
        private const val KEY_FACE_FEATURE = "avatar_face_feature"
        private const val KEY_BOY_HAIR = "avatar_boy_hair"
        private const val KEY_GIRL_HAIR = "avatar_girl_hair"
        private const val KEY_OPTIMIZED_RENDER = "optimized_render"
        private const val KEY_OPTIMIZED_MODE = "optimized_mode"
        private const val KEY_USER_OVERRIDE_RENDER = "user_override_render_mode"
        private const val KEY_AUTO_MATCH_APP = "auto_match_active_app"
        private const val KEY_APP_SPECIFIC_SKINS = "app_specific_skins"
        private const val KEY_ISLAND_TIME_MODE = "island_time_mode"
        private const val KEY_ISLAND_REEL_MODE = "island_reel_mode"
        private const val KEY_ISLAND_DEFAULTS_V2 = "island_defaults_v2_today"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_LAST_EXIT_DAY = "adaptive_last_exit_day"
        private const val KEY_LAST_EXIT_MS = "adaptive_last_exit_ms"
        private const val KEY_LAST_EXIT_EOD_MS = "adaptive_last_exit_eod_ms"
        private const val KEY_LAST_EXIT_USAGE = "adaptive_last_exit_usage"
    }
}
