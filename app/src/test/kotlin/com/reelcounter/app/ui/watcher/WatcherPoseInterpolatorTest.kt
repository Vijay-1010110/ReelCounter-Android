package com.reelcounter.app.ui.watcher

import com.reelcounter.app.domain.detection.TrackedAppCatalog
import com.reelcounter.app.domain.model.IslandMetricDisplayMode
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.domain.model.WatcherAvatarConfig
import com.reelcounter.app.domain.model.WatcherExpression
import com.reelcounter.app.domain.model.WatcherSkinCategory
import com.reelcounter.app.domain.model.WatcherSkinId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatcherPoseInterpolatorTest {

    @Test
    fun `blending across all 13 expressions keeps values finite and bounded`() {
        val current = WatcherPose().apply {
            copyFrom(WatcherExpressionPoses.poseFor(WatcherExpression.CALM))
        }
        val start = WatcherPose()

        for (expr in WatcherExpression.entries) {
            val target = WatcherExpressionPoses.poseFor(expr)
            assertTrue(
                "${expr.id} eyeScaleY finite",
                target.eyeScaleY.isFinite() && target.eyeScaleX.isFinite()
            )
            start.copyFrom(current)
            for (step in 0..10) {
                val t = step / 10f
                current.copyFrom(start)
                WatcherPoseInterpolator.blendPose(current, target, t)

                assertTrue("${expr.id} upperLid out of bounds", current.upperLid in 0f..1f)
                assertTrue("${expr.id} lowerLid out of bounds", current.lowerLid in 0f..1f)
                assertTrue("${expr.id} gazeX out of bounds", current.gazeX in -1f..1f)
                assertTrue("${expr.id} gazeY out of bounds", current.gazeY in -1f..1f)
                assertTrue("${expr.id} eyeScaleX finite", current.eyeScaleX.isFinite())
                assertTrue("${expr.id} eyeScaleY finite", current.eyeScaleY.isFinite())
                assertTrue("${expr.id} browY finite", current.browY.isFinite())
                assertTrue("${expr.id} mouthCurve finite", current.mouthCurve.isFinite())
                assertTrue("${expr.id} mouthOpen finite", current.mouthOpen.isFinite())
            }
        }
        assertEquals(MouthType.LAUGH, WatcherExpressionPoses.poseFor(WatcherExpression.AMUSED).mouthType)
    }

    @Test
    fun `all 29 skins across 6 categories have valid specs and palettes across all tiers`() {
        assertEquals(29, WatcherSkinId.entries.size)
        assertEquals(6, WatcherSkinCategory.entries.size)

        val avatar = WatcherAvatarConfig()
        for (skin in WatcherSkinId.entries) {
            val spec = WatcherSkins.specFor(skin)
            assertEquals(skin, spec.id)
            for (tier in 0..2) {
                val pal = WatcherSkins.resolvePalette(skin, tier, avatar)
                assertTrue("${skin.id} shellPrimary non-zero", pal.shellPrimary != 0 || skin == WatcherSkinId.FROSTED_GLASS)
                assertTrue("${skin.id} sclera non-zero", pal.sclera != 0)
            }
        }
    }

    @Test
    fun `per-app emoji override takes precedence over auto-match and global default`() {
        val igPkg = "com.instagram.android"
        val prefsSocialAuto = WatcherAppearancePrefs(
            skinId = WatcherSkinId.SOCIAL_YOUTUBE,
            autoMatchActiveApp = true,
            appSpecificSkins = mapOf("com.reddit.frontpage" to WatcherSkinId.SPORT_CRICKET_BAT)
        )
        assertEquals(WatcherSkinId.SOCIAL_INSTAGRAM, prefsSocialAuto.resolveSkinForPackage(igPkg))
        assertEquals(WatcherSkinId.SPORT_CRICKET_BAT, prefsSocialAuto.resolveSkinForPackage("com.reddit.frontpage"))
        assertEquals(WatcherSkinId.SOCIAL_YOUTUBE, prefsSocialAuto.resolveSkinForPackage("com.unknown.app"))

        // Auto-match only applies when the active global skin category is Social Logos
        val nonLogoPrefs = WatcherAppearancePrefs(
            skinId = WatcherSkinId.BIG_EYES,
            autoMatchActiveApp = true,
            appSpecificSkins = mapOf("com.reddit.frontpage" to WatcherSkinId.SPORT_TROPHY)
        )
        assertEquals(WatcherSkinId.BIG_EYES, nonLogoPrefs.resolveSkinForPackage(igPkg))
        assertEquals(WatcherSkinId.SPORT_TROPHY, nonLogoPrefs.resolveSkinForPackage("com.reddit.frontpage"))

        // In-app lists ALWAYS show associated social logo or explicit per-app emoji, never overridden by global island skin
        assertEquals(WatcherSkinId.SOCIAL_INSTAGRAM, nonLogoPrefs.resolveInAppSkinForPackage(igPkg))
        assertEquals(WatcherSkinId.SOCIAL_TIKTOK, nonLogoPrefs.resolveInAppSkinForPackage("com.ss.android.ugc.trill"))
        assertEquals(WatcherSkinId.SPORT_TROPHY, nonLogoPrefs.resolveInAppSkinForPackage("com.reddit.frontpage"))

        // Verify TikTok is never duplicated inside TrackedAppCatalog.defaultApps
        assertEquals(1, TrackedAppCatalog.defaultApps.count { it.displayName == "TikTok" })
        assertEquals("com.zhiliaoapp.musically", TrackedAppCatalog.canonicalPackage("com.ss.android.ugc.trill"))

        for (app in TrackedAppCatalog.defaultApps) {
            assertTrue(
                "${app.packageName} should map to a Social Logo skin",
                WatcherSkinId.socialLogoForPackage(app.packageName) != null
            )
        }
        assertEquals(IslandMetricDisplayMode.ACCUMULATED_TODAY, prefsSocialAuto.islandReelMode)
        assertEquals(IslandMetricDisplayMode.ACCUMULATED_TODAY, prefsSocialAuto.islandTimeMode)
    }

    @Test
    fun `scroll watch and blink curves remain bounded and finite`() {
        val spring = SpringFloat(value = 0.16f)
        for (i in 0..20) {
            val t = i / 20f
            val scroll = WatcherPoseInterpolator.sampleScrollWatch(t, targetGazeY = 0.42f)
            assertTrue(scroll.gazeY in -1f..1f)
            assertTrue(scroll.liftOffset.isFinite())
            assertTrue(scroll.browLift.isFinite())

            val blink = WatcherPoseInterpolator.sampleBlinkOpenness(t)
            assertTrue(blink in 0.06f..1f)

            spring.target = scroll.gazeY
            val stepped = spring.step(0.016f)
            assertTrue(stepped.isFinite())
        }
    }
}
