package com.reelcounter.app.ui.watcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.reelcounter.app.domain.model.AvatarBoyHair
import com.reelcounter.app.domain.model.AvatarFaceFeature
import com.reelcounter.app.domain.model.AvatarFaceShape
import com.reelcounter.app.domain.model.AvatarGirlHair
import com.reelcounter.app.domain.model.AvatarHairColor
import com.reelcounter.app.domain.model.AvatarSkinTone
import com.reelcounter.app.domain.model.WatcherAvatarConfig
import com.reelcounter.app.domain.model.WatcherSkinId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single shared hardware-accelerated [android.graphics.Canvas] renderer for all 29 skins,
 * 13 expressions, and customizable Boy/Girl faces.
 *
 * Strictly zero per-frame object allocations ([Paint], [Path], [RectF] are pre-allocated)
 * and zero [android.graphics.BlurMaskFilter] / `Canvas.saveLayer` calls.
 */
class WatcherCanvasRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val pathA = Path()
    private val pathB = Path()
    private val rectF = RectF()
    private val tmpRectF = RectF()

    // Cached palette lookup to avoid allocating SkinPalette copies inside draw()
    private var lastSkinId: WatcherSkinId? = null
    private var lastTier: Int = -1
    private var lastAvatarConfig: WatcherAvatarConfig? = null
    private var cachedPalette: SkinPalette = WatcherSkins.resolvePalette(
        WatcherSkinId.BIG_EYES,
        0,
        WatcherAvatarConfig()
    )

    // Pre-allocated scratch arrays for polygon/hair drawing
    private val octPtsX = FloatArray(8)
    private val octPtsY = FloatArray(8)

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        skinId: WatcherSkinId,
        pose: WatcherPose,
        avatarConfig: WatcherAvatarConfig,
        gazeX: Float,
        gazeY: Float,
        blinkOpenness: Float = 1f,
        headLift: Float = 0f,
        scrollBrowLift: Float = 0f,
        timeSec: Float = 0f,
        optimized: Boolean = true,
        statusOverride: Int? = null,
        isStartled: Boolean = false
    ) {
        val minDim = minOf(width, height)
        if (minDim <= 0f) return

        val spec = WatcherSkins.specFor(skinId)
        val tier = (statusOverride ?: pose.statusTier).coerceIn(0, 2)
        val pal = getCachedPalette(skinId, tier, avatarConfig)

        val breath = if (!optimized) {
            val speed = if (pose.energy < 0.5f) 1.3f else 2.4f
            val amp = if (pose.energy < 0.5f) 0.026f else 0.016f
            sin(timeSec * speed) * amp
        } else 0f

        val r = minDim * 0.415f
        val cx = width / 2f
        val cy = height / 2f - headLift * r * 0.16f + breath * r * 0.8f

        canvas.save()
        canvas.translate(cx, cy)

        // 0. Zero-allocation radial Bloom Halo when full quality (non-optimized) mode is active
        if (!optimized) {
            fillPaint.color = withAlpha(pal.shellGlow, 0.13f)
            canvas.drawCircle(0f, 0f, r * 1.18f, fillPaint)
            fillPaint.color = withAlpha(pal.shellGlow, 0.25f)
            canvas.drawCircle(0f, 0f, r * 1.09f, fillPaint)
        }

        // 1. Outer Skin Shell
        drawShell(canvas, r, spec, pal, tier, avatarConfig, gazeX, timeSec, optimized)

        // 2. Universal Face Rig inside normalized faceBox
        val fb = spec.faceBox
        canvas.save()
        canvas.translate(fb.x * r, (fb.y + pose.headDroop * 0.05f) * r)
        canvas.scale(fb.scale, fb.scale)
        drawUniversalFace(
            canvas = canvas,
            r = r,
            pal = pal,
            eyeStyle = spec.eyeStyle,
            pose = pose,
            fb = fb,
            gazeX = gazeX,
            gazeY = gazeY,
            blinkOpenness = blinkOpenness,
            scrollBrowLift = scrollBrowLift,
            timeSec = timeSec,
            optimized = optimized,
            isStartled = isStartled
        )
        canvas.restore()

        // 3. Optional Skin Overlay (hair bangs / glasses / glass sheen)
        drawSkinOverlay(canvas, r, spec, pal, tier, avatarConfig, optimized)

        canvas.restore()
    }

    private fun getCachedPalette(
        skinId: WatcherSkinId,
        tier: Int,
        avatarConfig: WatcherAvatarConfig
    ): SkinPalette {
        if (skinId != lastSkinId || tier != lastTier || avatarConfig != lastAvatarConfig) {
            lastSkinId = skinId
            lastTier = tier
            lastAvatarConfig = avatarConfig
            cachedPalette = WatcherSkins.resolvePalette(skinId, tier, avatarConfig)
        }
        return cachedPalette
    }

    private fun drawShell(
        canvas: Canvas,
        r: Float,
        spec: WatcherSkinSpec,
        pal: SkinPalette,
        tier: Int,
        avatarConfig: WatcherAvatarConfig,
        lookX: Float,
        timeSec: Float,
        optimized: Boolean
    ) {
        when (spec.id) {
            WatcherSkinId.CLASSIC_ORB,
            WatcherSkinId.BIG_EYES,
            WatcherSkinId.LEGACY_FLAT -> {
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r, fillPaint)
                if (!optimized && spec.id != WatcherSkinId.LEGACY_FLAT) {
                    strokePaint.color = withAlpha(pal.shellRim, 0.35f)
                    strokePaint.strokeWidth = (r * 0.04f).coerceAtLeast(1f)
                    canvas.drawCircle(0f, 0f, r, strokePaint)
                }
            }

            WatcherSkinId.MATTE_MINIMAL -> {
                val ringW = (r * 0.11f).coerceAtLeast(2.2f)
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r - ringW * 0.5f, fillPaint)
                strokePaint.color = pal.shellRim
                strokePaint.strokeWidth = ringW
                canvas.drawCircle(0f, 0f, r - ringW * 0.5f, strokePaint)
            }

            WatcherSkinId.SQUISHY_BLOB -> {
                fillPaint.color = pal.shellPrimary
                rectF.set(-r * 0.98f, r * 0.03f - r * 0.94f, r * 0.98f, r * 0.03f + r * 0.94f)
                canvas.drawOval(rectF, fillPaint)
                if (!optimized) {
                    strokePaint.color = withAlpha(pal.shellRim, 0.30f)
                    strokePaint.strokeWidth = (r * 0.035f).coerceAtLeast(1f)
                    canvas.drawOval(rectF, strokePaint)
                }
            }

            WatcherSkinId.CYBER_BOT -> {
                val sway = if (optimized) lookX * 0.14f else (sin(timeSec * 4f) * 0.06f + lookX * 0.14f)
                val baseY = -r * 0.78f
                val tipX = sway * r * 0.5f
                val tipY = -r * 1.04f
                strokePaint.color = pal.shellHighlight
                strokePaint.strokeWidth = (r * 0.07f).coerceAtLeast(2f)
                canvas.drawLine(0f, baseY, tipX, tipY, strokePaint)
                fillPaint.color = pal.shellRim
                canvas.drawCircle(tipX, tipY, r * 0.10f, fillPaint)

                // Side ear pods
                val podW = r * 0.16f
                val podH = r * 0.44f
                fillPaint.color = pal.shellHighlight
                rectF.set(-r * 1.02f, -podH * 0.45f, -r * 1.02f + podW, podH * 0.55f)
                canvas.drawRoundRect(rectF, podW * 0.4f, podW * 0.4f, fillPaint)
                rectF.set(r * 1.02f - podW, -podH * 0.45f, r * 1.02f, podH * 0.55f)
                canvas.drawRoundRect(rectF, podW * 0.4f, podW * 0.4f, fillPaint)

                // Outer chassis
                val boxW = r * 1.88f
                val boxH = r * 1.62f
                val bx = -boxW / 2f
                val by = -boxH / 2f + r * 0.05f
                fillPaint.color = pal.shellPrimary
                rectF.set(bx, by, bx + boxW, by + boxH)
                canvas.drawRoundRect(rectF, r * 0.48f, r * 0.48f, fillPaint)
                strokePaint.color = withAlpha(pal.shellRim, 0.85f)
                strokePaint.strokeWidth = (r * 0.055f).coerceAtLeast(1.8f)
                canvas.drawRoundRect(rectF, r * 0.48f, r * 0.48f, strokePaint)

                // Dark OLED inner visor
                val pad = r * 0.14f
                fillPaint.color = COLOR_OLED_VISOR
                rectF.set(bx + pad, by + pad, bx + boxW - pad, by + boxH - pad)
                canvas.drawRoundRect(rectF, r * 0.36f, r * 0.36f, fillPaint)
            }

            WatcherSkinId.NEKO_CAT -> {
                // Cat ears
                for (i in 0..1) {
                    val side = if (i == 0) -1f else 1f
                    canvas.save()
                    canvas.translate(side * r * 0.56f, -r * 0.52f)
                    canvas.rotate(side * 16f)

                    pathA.reset()
                    pathA.moveTo(-r * 0.28f, r * 0.16f)
                    pathA.quadTo(0f, -r * 0.62f, side * r * 0.16f, -r * 0.48f)
                    pathA.quadTo(r * 0.28f, -r * 0.20f, r * 0.26f, r * 0.18f)
                    pathA.close()
                    fillPaint.color = pal.shellPrimary
                    canvas.drawPath(pathA, fillPaint)

                    pathA.reset()
                    pathA.moveTo(-r * 0.14f, r * 0.08f)
                    pathA.quadTo(0f, -r * 0.38f, side * r * 0.09f, -r * 0.29f)
                    pathA.quadTo(r * 0.14f, -r * 0.10f, r * 0.13f, r * 0.08f)
                    pathA.close()
                    fillPaint.color = withAlpha(pal.blush, 0.72f)
                    canvas.drawPath(pathA, fillPaint)
                    canvas.restore()
                }

                // Kitty head
                fillPaint.color = pal.shellPrimary
                rectF.set(-r * 0.98f, r * 0.08f - r * 0.90f, r * 0.98f, r * 0.08f + r * 0.90f)
                canvas.drawOval(rectF, fillPaint)

                // Tabby forehead stripes
                strokePaint.color = withAlpha(pal.shellRim, 0.32f)
                strokePaint.strokeWidth = (r * 0.06f).coerceAtLeast(1.5f)
                for (i in -1..1) {
                    val sx = i * 0.14f
                    canvas.drawLine(r * sx, -r * 0.74f, r * sx * 0.8f, -r * 0.56f, strokePaint)
                }
            }

            WatcherSkinId.GHOST_BOO -> {
                val wave = if (optimized) 0f else timeSec * 4.2f
                pathA.reset()
                rectF.set(-r * 0.90f, -r * 0.08f - r * 0.90f, r * 0.90f, -r * 0.08f + r * 0.90f)
                pathA.arcTo(rectF, 180f, 180f, true)
                val rightX = r * 0.90f
                val bottomY = r * 0.86f
                pathA.lineTo(rightX, bottomY)

                val scallops = 3
                val step = (r * 1.8f) / scallops
                for (i in 0 until scallops) {
                    val sx = rightX - i * step
                    val ex = sx - step
                    val midX = (sx + ex) / 2f
                    val crest = if (optimized) 0f else sin(wave + i * 1.8f) * r * 0.08f
                    val ctrlY = bottomY + (if (i % 2 == 0) 1f else -0.6f) * r * 0.22f + crest
                    pathA.quadTo(midX, ctrlY, ex, bottomY - crest * 0.5f)
                }
                pathA.close()

                fillPaint.color = pal.shellPrimary
                canvas.drawPath(pathA, fillPaint)
                strokePaint.color = withAlpha(pal.shellRim, 0.28f)
                strokePaint.strokeWidth = (r * 0.03f).coerceAtLeast(1f)
                canvas.drawPath(pathA, strokePaint)
            }

            WatcherSkinId.FROSTED_GLASS -> {
                fillPaint.color = withAlpha(pal.shellPrimary, 0.38f)
                canvas.drawCircle(0f, 0f, r, fillPaint)
                strokePaint.color = withAlpha(pal.shellRim, 0.72f)
                strokePaint.strokeWidth = (r * 0.055f).coerceAtLeast(1.5f)
                canvas.drawCircle(0f, 0f, r, strokePaint)
            }

            WatcherSkinId.BRILLIANT_GEO -> {
                val size = r * 1.82f
                val bx = -size / 2f
                val by = -size / 2f
                val strokeW = (r * 0.06f).coerceAtLeast(2f)

                // Top geometric puzzle nub
                rectF.set(-r * 0.28f, by - r * 0.16f, r * 0.28f, by + r * 0.08f)
                fillPaint.color = pal.accent
                canvas.drawRoundRect(rectF, r * 0.08f, r * 0.08f, fillPaint)
                strokePaint.color = pal.shellRim
                strokePaint.strokeWidth = strokeW
                canvas.drawRoundRect(rectF, r * 0.08f, r * 0.08f, strokePaint)

                // Main squircle body
                rectF.set(bx, by, bx + size, by + size)
                fillPaint.color = pal.shellPrimary
                canvas.drawRoundRect(rectF, r * 0.44f, r * 0.44f, fillPaint)

                // 2-tone flat cel shadow clipped to squircle
                pathA.reset()
                pathA.addRoundRect(rectF, r * 0.44f, r * 0.44f, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(pathA)
                pathB.reset()
                pathB.moveTo(r * 0.95f, -r * 0.25f)
                pathB.lineTo(r * 0.95f, r * 0.95f)
                pathB.lineTo(-r * 0.55f, r * 0.95f)
                pathB.quadTo(r * 0.45f, r * 0.65f, r * 0.95f, -r * 0.25f)
                pathB.close()
                fillPaint.color = pal.shellSecondary
                canvas.drawPath(pathB, fillPaint)
                canvas.restore()

                // Bold ink outline
                strokePaint.color = pal.shellRim
                strokePaint.strokeWidth = strokeW
                canvas.drawRoundRect(rectF, r * 0.44f, r * 0.44f, strokePaint)
            }

            WatcherSkinId.BRILLIANT_SPARK -> {
                val strokeW = (r * 0.06f).coerceAtLeast(2f)
                for (i in 0 until 8) {
                    val ang = (i / 8.0) * PI * 2.0 + PI / 8.0
                    octPtsX[i] = (cos(ang) * r * 1.04f).toFloat()
                    octPtsY[i] = (sin(ang) * r * 1.04f).toFloat()
                }
                buildRoundedPolygonPath(pathA, octPtsX, octPtsY, 8, 0.24f)
                fillPaint.color = pal.shellPrimary
                canvas.drawPath(pathA, fillPaint)

                canvas.save()
                canvas.clipPath(pathA)
                // Top-left cel highlight facet
                pathB.reset()
                pathB.moveTo(-r * 1.1f, -r * 1.1f)
                pathB.lineTo(r * 0.55f, -r * 1.1f)
                pathB.lineTo(-r * 1.1f, r * 0.35f)
                pathB.close()
                fillPaint.color = withAlpha(pal.shellHighlight, 0.35f)
                canvas.drawPath(pathB, fillPaint)

                // Bottom-right cel shadow facet
                pathB.reset()
                pathB.moveTo(r * 1.1f, -r * 0.3f)
                pathB.lineTo(r * 1.1f, r * 1.1f)
                pathB.lineTo(-r * 0.45f, r * 1.1f)
                pathB.close()
                fillPaint.color = pal.shellSecondary
                canvas.drawPath(pathB, fillPaint)
                canvas.restore()

                strokePaint.color = pal.shellRim
                strokePaint.strokeWidth = strokeW
                canvas.drawPath(pathA, strokePaint)
            }

            WatcherSkinId.BOY_AVATAR -> {
                drawHumanShell(canvas, r, tier, avatarConfig, isGirl = false)
            }

            WatcherSkinId.GIRL_AVATAR -> {
                drawHumanShell(canvas, r, tier, avatarConfig, isGirl = true)
            }

            WatcherSkinId.SOCIAL_INSTAGRAM -> {
                val size = r * 1.84f
                val bx = -size / 2f
                val by = -size / 2f
                rectF.set(bx, by, bx + size, by + size)
                fillPaint.color = pal.shellPrimary
                canvas.drawRoundRect(rectF, r * 0.46f, r * 0.46f, fillPaint)

                if (!optimized) {
                    pathA.reset()
                    pathA.addRoundRect(rectF, r * 0.46f, r * 0.46f, Path.Direction.CW)
                    canvas.save()
                    canvas.clipPath(pathA)
                    fillPaint.color = withAlpha(pal.shellHighlight, 0.55f)
                    canvas.drawCircle(bx + size * 0.16f, by + size * 0.88f, r * 0.72f, fillPaint)
                    fillPaint.color = withAlpha(pal.shellSecondary, 0.65f)
                    canvas.drawCircle(bx + size * 0.86f, by + size * 0.14f, r * 0.76f, fillPaint)
                    canvas.restore()
                }

                if (tier > 0) {
                    strokePaint.color = if (tier == 2) COLOR_TIER_2 else COLOR_TIER_1
                    strokePaint.strokeWidth = (r * 0.08f).coerceAtLeast(2f)
                    canvas.drawRoundRect(rectF, r * 0.46f, r * 0.46f, strokePaint)
                }

                val pad = r * 0.19f
                rectF.set(bx + pad, by + pad, bx + size - pad, by + size - pad)
                strokePaint.color = withAlpha(Color.WHITE, 0.92f)
                strokePaint.strokeWidth = (r * 0.065f).coerceAtLeast(1.5f)
                canvas.drawRoundRect(rectF, r * 0.30f, r * 0.30f, strokePaint)

                fillPaint.color = withAlpha(Color.WHITE, 0.95f)
                canvas.drawCircle(r * 0.46f, -r * 0.46f, r * 0.075f, fillPaint)
            }

            WatcherSkinId.SOCIAL_YOUTUBE -> {
                val w = r * 2.02f
                val h = r * 1.48f
                val bx = -w / 2f
                val by = -h / 2f
                rectF.set(bx, by, bx + w, by + h)
                fillPaint.color = pal.shellPrimary
                canvas.drawRoundRect(rectF, r * 0.40f, r * 0.40f, fillPaint)

                if (!optimized) {
                    tmpRectF.set(bx + r * 0.08f, by + r * 0.06f, bx + w - r * 0.08f, by + r * 0.06f + h * 0.35f)
                    fillPaint.color = withAlpha(Color.WHITE, 0.12f)
                    canvas.drawRoundRect(tmpRectF, r * 0.30f, r * 0.30f, fillPaint)
                }

                if (tier > 0) {
                    strokePaint.color = if (tier == 2) COLOR_LIGHT_CORAL else COLOR_TIER_1_LIGHT
                    strokePaint.strokeWidth = (r * 0.075f).coerceAtLeast(2f)
                    canvas.drawRoundRect(rectF, r * 0.40f, r * 0.40f, strokePaint)
                }

                pathA.reset()
                pathA.moveTo(-r * 0.20f, -r * 0.30f)
                pathA.lineTo(r * 0.36f, 0f)
                pathA.lineTo(-r * 0.20f, r * 0.30f)
                pathA.close()
                fillPaint.color = withAlpha(Color.WHITE, 0.18f)
                canvas.drawPath(pathA, fillPaint)
            }

            WatcherSkinId.SOCIAL_TIKTOK -> {
                fillPaint.color = if (tier == 2) COLOR_TIKTOK_ROSE else COLOR_TIKTOK_CYAN
                traceTikTokNotePath(pathA, r, -r * 0.10f, -r * 0.05f)
                canvas.drawPath(pathA, fillPaint)

                fillPaint.color = if (tier == 1) COLOR_TIER_1 else COLOR_TIKTOK_PINK
                traceTikTokNotePath(pathA, r, r * 0.10f, r * 0.05f)
                canvas.drawPath(pathA, fillPaint)

                fillPaint.color = pal.shellPrimary
                traceTikTokNotePath(pathA, r, 0f, 0f)
                canvas.drawPath(pathA, fillPaint)
                strokePaint.color = withAlpha(pal.shellRim, 0.88f)
                strokePaint.strokeWidth = (r * 0.055f).coerceAtLeast(1.5f)
                canvas.drawPath(pathA, strokePaint)
            }

            WatcherSkinId.SOCIAL_FACEBOOK -> {
                val size = r * 1.82f
                val bx = -size / 2f
                val by = -size / 2f
                rectF.set(bx, by, bx + size, by + size)
                fillPaint.color = pal.shellPrimary
                canvas.drawRoundRect(rectF, r * 0.46f, r * 0.46f, fillPaint)

                textPaint.color = withAlpha(Color.WHITE, 0.16f)
                textPaint.textSize = (r * 1.30f).coerceAtLeast(10f)
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("f", r * 0.72f, r * 0.78f, textPaint)
                textPaint.textAlign = Paint.Align.CENTER

                if (tier > 0) {
                    strokePaint.color = if (tier == 2) COLOR_LIGHT_CORAL else COLOR_TIER_1
                    strokePaint.strokeWidth = (r * 0.08f).coerceAtLeast(2f)
                    canvas.drawRoundRect(rectF, r * 0.46f, r * 0.46f, strokePaint)
                }
            }

            WatcherSkinId.SOCIAL_SNAPCHAT -> {
                val size = r * 1.82f
                val bx = -size / 2f
                val by = -size / 2f
                rectF.set(bx, by, bx + size, by + size)
                fillPaint.color = pal.shellPrimary
                canvas.drawRoundRect(rectF, r * 0.44f, r * 0.44f, fillPaint)

                pathA.reset()
                rectF.set(-r * 0.62f, -r * 0.08f - r * 0.62f, r * 0.62f, -r * 0.08f + r * 0.62f)
                pathA.arcTo(rectF, 180f, 180f, true)
                pathA.quadTo(r * 0.68f, r * 0.46f, r * 0.82f, r * 0.56f)
                pathA.quadTo(r * 0.55f, r * 0.72f, r * 0.25f, r * 0.64f)
                pathA.quadTo(0f, r * 0.76f, -r * 0.25f, r * 0.64f)
                pathA.quadTo(-r * 0.55f, r * 0.72f, -r * 0.82f, r * 0.56f)
                pathA.quadTo(-r * 0.68f, r * 0.46f, -r * 0.62f, -r * 0.08f)
                pathA.close()
                fillPaint.color = Color.WHITE
                canvas.drawPath(pathA, fillPaint)
                strokePaint.color = COLOR_INK
                strokePaint.strokeWidth = (r * 0.065f).coerceAtLeast(2f)
                canvas.drawPath(pathA, strokePaint)
            }

            WatcherSkinId.SOCIAL_X -> {
                val strokeW = (r * 0.065f).coerceAtLeast(2.0f)

                // 1. Hollow diagonal '/' bar with EVEN_ODD cutouts + luminous silhouette rim
                pathA.reset()
                pathA.fillType = Path.FillType.EVEN_ODD
                pathA.moveTo(r * 0.46f, -r * 0.92f)
                pathA.lineTo(r * 0.92f, -r * 0.92f)
                pathA.lineTo(-r * 0.46f, r * 0.92f)
                pathA.lineTo(-r * 0.92f, r * 0.92f)
                pathA.close()

                // Cutout 1: upper-right hollow slot
                pathA.moveTo(r * 0.52f, -r * 0.77f)
                pathA.lineTo(r * 0.14f, -r * 0.25f)
                pathA.lineTo(r * 0.30f, -r * 0.25f)
                pathA.lineTo(r * 0.68f, -r * 0.77f)
                pathA.close()

                // Cutout 2: lower-left hollow slot
                pathA.moveTo(-r * 0.52f, r * 0.77f)
                pathA.lineTo(-r * 0.14f, r * 0.25f)
                pathA.lineTo(-r * 0.30f, r * 0.25f)
                pathA.lineTo(-r * 0.68f, r * 0.77f)
                pathA.close()

                fillPaint.color = pal.shellSecondary
                canvas.drawPath(pathA, fillPaint)
                strokePaint.color = pal.shellRim
                strokePaint.strokeWidth = strokeW * 0.9f
                canvas.drawPath(pathA, strokePaint)
                pathA.fillType = Path.FillType.WINDING

                // 2. Solid beveled '\' bar directly carrying the eyes & mouth (no outer circle)
                pathA.reset()
                pathA.moveTo(-r * 0.94f, -r * 0.92f)
                pathA.lineTo(-r * 0.34f, -r * 0.92f)
                pathA.quadTo(-r * 0.06f, -r * 0.48f, r * 0.18f, -r * 0.12f)
                pathA.quadTo(r * 0.35f, r * 0.12f, r * 0.94f, r * 0.92f)
                pathA.lineTo(r * 0.34f, r * 0.92f)
                pathA.quadTo(r * 0.06f, r * 0.48f, -r * 0.18f, r * 0.12f)
                pathA.quadTo(-r * 0.35f, -r * 0.12f, -r * 0.94f, -r * 0.92f)
                pathA.close()

                fillPaint.color = pal.shellPrimary
                canvas.drawPath(pathA, fillPaint)
                strokePaint.color = if (tier > 0) pal.shellGlow else pal.shellRim
                strokePaint.strokeWidth = strokeW
                canvas.drawPath(pathA, strokePaint)

                // Sculpted X center bridge without enclosing circle
                rectF.set(-r * 0.50f, r * 0.02f - r * 0.34f, r * 0.50f, r * 0.02f + r * 0.34f)
                fillPaint.color = pal.shellPrimary
                canvas.drawOval(rectF, fillPaint)
            }

            WatcherSkinId.SOCIAL_REDDIT -> {
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r, fillPaint)

                val sway = (if (optimized) 0f else sin(timeSec * 3.5f) * 0.05f) + lookX * 0.10f
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = (r * 0.065f).coerceAtLeast(1.8f)
                pathA.reset()
                pathA.moveTo(0f, -r * 0.56f)
                pathA.lineTo(r * (0.14f + sway), -r * 0.86f)
                pathA.lineTo(r * (0.42f + sway), -r * 0.78f)
                canvas.drawPath(pathA, strokePaint)

                fillPaint.color = Color.WHITE
                canvas.drawCircle(r * (0.44f + sway), -r * 0.77f, r * 0.10f, fillPaint)
                canvas.drawCircle(-r * 0.72f, -r * 0.04f, r * 0.15f, fillPaint)
                canvas.drawCircle(r * 0.72f, -r * 0.04f, r * 0.15f, fillPaint)
                rectF.set(-r * 0.74f, r * 0.10f - r * 0.58f, r * 0.74f, r * 0.10f + r * 0.58f)
                canvas.drawOval(rectF, fillPaint)
            }

            WatcherSkinId.SOCIAL_THREADS -> {
                val size = r * 1.82f
                val bx = -size / 2f
                val by = -size / 2f
                rectF.set(bx, by, bx + size, by + size)
                fillPaint.color = pal.shellPrimary
                canvas.drawRoundRect(rectF, r * 0.46f, r * 0.46f, fillPaint)
                strokePaint.color = withAlpha(pal.shellRim, 0.55f)
                strokePaint.strokeWidth = (r * 0.055f).coerceAtLeast(1.5f)
                canvas.drawRoundRect(rectF, r * 0.46f, r * 0.46f, strokePaint)

                strokePaint.color = if (tier > 0) pal.shellRim else withAlpha(Color.WHITE, 0.88f)
                strokePaint.strokeWidth = (r * 0.08f).coerceAtLeast(2.0f)
                rectF.set(-r * 0.78f, -r * 0.78f, r * 0.78f, r * 0.78f)
                canvas.drawArc(rectF, -20.05f, 347.6f, false, strokePaint)
            }

            WatcherSkinId.SOCIAL_LINKEDIN -> {
                val size = r * 1.82f
                val bx = -size / 2f
                val by = -size / 2f
                rectF.set(bx, by, bx + size, by + size)
                fillPaint.color = pal.shellPrimary
                canvas.drawRoundRect(rectF, r * 0.36f, r * 0.36f, fillPaint)

                textPaint.color = withAlpha(Color.WHITE, 0.22f)
                textPaint.textSize = (r * 0.34f).coerceAtLeast(8f)
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("in", bx + r * 0.16f, by + r * 0.42f, textPaint)
                textPaint.textAlign = Paint.Align.CENTER

                if (tier > 0) {
                    strokePaint.color = if (tier == 2) COLOR_LIGHT_CORAL else COLOR_TIER_1
                    strokePaint.strokeWidth = (r * 0.08f).coerceAtLeast(2f)
                    canvas.drawRoundRect(rectF, r * 0.36f, r * 0.36f, strokePaint)
                }
            }

            WatcherSkinId.SOCIAL_PINTEREST -> {
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r, fillPaint)

                strokePaint.color = withAlpha(Color.WHITE, 0.28f)
                strokePaint.strokeWidth = (r * 0.10f).coerceAtLeast(2f)
                canvas.drawLine(-r * 0.42f, r * 0.36f, -r * 0.62f, r * 0.78f, strokePaint)

                if (tier > 0) {
                    strokePaint.color = if (tier == 2) COLOR_LIGHT_CORAL else COLOR_TIER_1_LIGHT
                    strokePaint.strokeWidth = (r * 0.08f).coerceAtLeast(2f)
                    canvas.drawCircle(0f, 0f, r * 0.96f, strokePaint)
                }
            }

            WatcherSkinId.SPORT_FOOTBALL -> {
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r, fillPaint)

                pathA.reset()
                pathA.addCircle(0f, 0f, r, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(pathA)

                fillPaint.color = pal.shellSecondary
                canvas.drawCircle(r * 0.14f, r * 0.22f, r * 0.98f, fillPaint)
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(-r * 0.08f, -r * 0.12f, r * 0.96f, fillPaint)

                strokePaint.color = withAlpha(COLOR_INK, 0.22f)
                strokePaint.strokeWidth = (r * 0.035f).coerceAtLeast(1.2f)
                for (pIdx in FOOTBALL_PATCH_X.indices) {
                    val pxRatio = FOOTBALL_PATCH_X[pIdx]
                    val pyRatio = FOOTBALL_PATCH_Y[pIdx]
                    val prRatio = FOOTBALL_PATCH_R[pIdx]
                    val pcx = pxRatio * r
                    val pcy = pyRatio * r
                    pathB.reset()
                    for (v in 0 until 5) {
                        val a = (v / 5.0) * PI * 2.0 - PI / 2.0
                        val vx = pcx + (cos(a) * prRatio * r).toFloat()
                        val vy = pcy + (sin(a) * prRatio * r).toFloat()
                        if (v == 0) pathB.moveTo(vx, vy) else pathB.lineTo(vx, vy)
                    }
                    pathB.close()
                    fillPaint.color = COLOR_FOOTBALL_PATCH
                    canvas.drawPath(pathB, fillPaint)
                    canvas.drawLine(pcx, pcy, pxRatio * r * 0.56f, pyRatio * r * 0.56f, strokePaint)
                }
                canvas.restore()

                strokePaint.color = if (tier > 0) pal.shellRim else COLOR_INK
                strokePaint.strokeWidth = (r * 0.06f).coerceAtLeast(2f)
                canvas.drawCircle(0f, 0f, r, strokePaint)
            }

            WatcherSkinId.SPORT_BASKETBALL -> {
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r, fillPaint)

                pathA.reset()
                pathA.addCircle(0f, 0f, r, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(pathA)

                strokePaint.color = withAlpha(COLOR_BASKETBALL_INK, 0.42f)
                strokePaint.strokeWidth = (r * 0.055f).coerceAtLeast(1.8f)
                canvas.drawCircle(-r * 1.18f, 0f, r * 0.72f, strokePaint)
                canvas.drawCircle(r * 1.18f, 0f, r * 0.72f, strokePaint)

                strokePaint.color = withAlpha(COLOR_BASKETBALL_INK, 0.22f)
                canvas.drawLine(0f, -r, 0f, r, strokePaint)
                canvas.drawLine(-r, r * 0.12f, r, r * 0.12f, strokePaint)
                canvas.restore()

                strokePaint.color = COLOR_BASKETBALL_INK
                strokePaint.strokeWidth = (r * 0.06f).coerceAtLeast(2f)
                canvas.drawCircle(0f, 0f, r, strokePaint)
            }

            WatcherSkinId.SPORT_CRICKET_BAT -> {
                val strokeW = (r * 0.048f).coerceAtLeast(1.8f)
                canvas.save()
                canvas.translate(0f, r * 0.18f)
                canvas.rotate(-8.02f)
                canvas.translate(0f, -r * 0.18f)

                val hw = r * 0.16f
                fillPaint.color = COLOR_INK
                rectF.set(-hw * 0.78f, -r * 1.06f - r * 0.075f, hw * 0.78f, -r * 1.06f + r * 0.075f)
                canvas.drawOval(rectF, fillPaint)

                fillPaint.color = pal.shellRim
                strokePaint.color = COLOR_INK
                strokePaint.strokeWidth = strokeW
                rectF.set(-hw / 2f, -r * 1.02f, hw / 2f, -r * 0.38f)
                canvas.drawRoundRect(rectF, r * 0.06f, r * 0.06f, fillPaint)
                canvas.drawRoundRect(rectF, r * 0.06f, r * 0.06f, strokePaint)

                strokePaint.color = withAlpha(COLOR_INK, 0.35f)
                strokePaint.strokeWidth = (r * 0.032f).coerceAtLeast(1.1f)
                for (gy in CRICKET_GRIP_Y) {
                    canvas.drawLine(-hw * 0.42f, gy * r, hw * 0.42f, (gy - 0.04f) * r, strokePaint)
                }

                val bw = r * 0.58f
                val topY = -r * 0.42f
                val botY = r * 1.02f
                pathA.reset()
                pathA.moveTo(-hw * 0.48f, topY)
                pathA.lineTo(hw * 0.48f, topY)
                pathA.lineTo(bw * 0.48f, topY + r * 0.24f)
                pathA.lineTo(bw * 0.52f, botY - r * 0.22f)
                pathA.quadTo(bw * 0.48f, botY, 0f, botY + r * 0.05f)
                pathA.quadTo(-bw * 0.48f, botY, -bw * 0.52f, botY - r * 0.22f)
                pathA.lineTo(-bw * 0.48f, topY + r * 0.24f)
                pathA.close()

                fillPaint.color = pal.shellPrimary
                canvas.drawPath(pathA, fillPaint)

                canvas.save()
                canvas.clipPath(pathA)
                pathB.reset()
                pathB.moveTo(-hw * 0.48f, topY)
                pathB.lineTo(0f, topY + r * 0.20f)
                pathB.lineTo(hw * 0.48f, topY)
                pathB.close()
                fillPaint.color = withAlpha(pal.shellSecondary, 0.42f)
                canvas.drawPath(pathB, fillPaint)

                strokePaint.color = COLOR_CRICKET_RIDGE
                strokePaint.strokeWidth = (r * 0.036f).coerceAtLeast(1.3f)
                canvas.drawLine(0f, botY - r * 0.24f, 0f, botY + r * 0.02f, strokePaint)
                canvas.restore()

                strokePaint.color = COLOR_INK
                strokePaint.strokeWidth = strokeW
                canvas.drawPath(pathA, strokePaint)
                canvas.restore()
            }

            WatcherSkinId.SPORT_TENNIS -> {
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r, fillPaint)

                pathA.reset()
                pathA.addCircle(0f, 0f, r, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(pathA)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = (r * 0.085f).coerceAtLeast(2.2f)
                canvas.drawCircle(-r * 1.18f, 0f, r * 0.66f, strokePaint)
                canvas.drawCircle(r * 1.18f, 0f, r * 0.66f, strokePaint)
                canvas.restore()

                strokePaint.color = pal.shellRim
                strokePaint.strokeWidth = (r * 0.05f).coerceAtLeast(1.8f)
                canvas.drawCircle(0f, 0f, r, strokePaint)
            }

            WatcherSkinId.SPORT_BASEBALL -> {
                fillPaint.color = pal.shellPrimary
                canvas.drawCircle(0f, 0f, r, fillPaint)

                pathA.reset()
                pathA.addCircle(0f, 0f, r, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(pathA)
                strokePaint.color = pal.shellRim
                strokePaint.strokeWidth = (r * 0.045f).coerceAtLeast(1.5f)
                val arcR = r * 0.65f
                for (i in 0..1) {
                    val side = if (i == 0) -1f else 1f
                    val arcCx = side * r * 1.18f
                    canvas.drawCircle(arcCx, 0f, arcR, strokePaint)
                    for (deg in -52..52 step 26) {
                        val degAngle = if (side > 0f) 180 + deg else deg
                        val ang = (degAngle * PI / 180.0).toFloat()
                        val sx = arcCx + cos(ang) * arcR
                        val sy = sin(ang) * arcR
                        canvas.drawLine(sx - r * 0.06f, sy - r * 0.04f, sx + r * 0.06f, sy + r * 0.04f, strokePaint)
                    }
                }
                canvas.restore()

                strokePaint.color = COLOR_BEANIE_CUFF
                strokePaint.strokeWidth = (r * 0.05f).coerceAtLeast(1.8f)
                canvas.drawCircle(0f, 0f, r, strokePaint)
            }

            WatcherSkinId.SPORT_TROPHY -> {
                val strokeW = (r * 0.05f).coerceAtLeast(1.8f)
                strokePaint.color = pal.shellSecondary
                strokePaint.strokeWidth = (r * 0.11f).coerceAtLeast(3f)
                rectF.set(-r * 0.68f - r * 0.34f, -r * 0.24f - r * 0.34f, -r * 0.68f + r * 0.34f, -r * 0.24f + r * 0.34f)
                canvas.drawArc(rectF, 99f, 180f, false, strokePaint)
                rectF.set(r * 0.68f - r * 0.34f, -r * 0.24f - r * 0.34f, r * 0.68f + r * 0.34f, -r * 0.24f + r * 0.34f)
                canvas.drawArc(rectF, -81f, 180f, false, strokePaint)

                fillPaint.color = pal.shellSecondary
                canvas.drawRect(-r * 0.14f, r * 0.46f, r * 0.14f, r * 0.80f, fillPaint)

                fillPaint.color = COLOR_BEANIE_CUFF
                strokePaint.color = COLOR_INK
                strokePaint.strokeWidth = strokeW
                rectF.set(-r * 0.46f, r * 0.74f, r * 0.46f, r * 0.98f)
                canvas.drawRoundRect(rectF, r * 0.08f, r * 0.08f, fillPaint)
                canvas.drawRoundRect(rectF, r * 0.08f, r * 0.08f, strokePaint)

                pathA.reset()
                pathA.moveTo(-r * 0.76f, -r * 0.78f)
                pathA.lineTo(r * 0.76f, -r * 0.78f)
                pathA.cubicTo(r * 0.78f, r * 0.25f, r * 0.38f, r * 0.54f, 0f, r * 0.54f)
                pathA.cubicTo(-r * 0.38f, r * 0.54f, -r * 0.78f, r * 0.25f, -r * 0.76f, -r * 0.78f)
                pathA.close()
                fillPaint.color = pal.shellPrimary
                canvas.drawPath(pathA, fillPaint)
                canvas.drawPath(pathA, strokePaint)
            }
        }
    }

    private fun traceTikTokNotePath(path: Path, r: Float, ox: Float, oy: Float) {
        path.reset()
        rectF.set(ox - r * 0.06f - r * 0.76f, oy + r * 0.18f - r * 0.68f, ox - r * 0.06f + r * 0.76f, oy + r * 0.18f + r * 0.68f)
        path.addOval(rectF, Path.Direction.CW)
        path.moveTo(ox + r * 0.24f, oy + r * 0.10f)
        path.lineTo(ox + r * 0.24f, oy - r * 0.94f)
        path.lineTo(ox + r * 0.52f, oy - r * 0.94f)
        path.quadTo(ox + r * 0.56f, oy - r * 0.64f, ox + r * 0.90f, oy - r * 0.54f)
        path.lineTo(ox + r * 0.90f, oy - r * 0.28f)
        path.quadTo(ox + r * 0.60f, oy - r * 0.34f, ox + r * 0.52f, oy - r * 0.52f)
        path.lineTo(ox + r * 0.52f, oy + r * 0.24f)
        path.close()
    }

    private fun drawHumanShell(
        canvas: Canvas,
        r: Float,
        tier: Int,
        avatarConfig: WatcherAvatarConfig,
        isGirl: Boolean
    ) {
        val toneBase = argb(avatarConfig.skinTone.baseHex)
        val toneShadow = argb(avatarConfig.skinTone.shadowHex)
        val hairBase = argb(avatarConfig.hairColor.baseHex)
        val tierColor = when (tier) {
            2 -> COLOR_TIER_2
            1 -> COLOR_TIER_1
            else -> COLOR_TIER_0
        }
        val strokeW = (r * 0.042f).coerceAtLeast(1.5f)

        // 1. Back hair layer
        fillPaint.color = hairBase
        strokePaint.color = COLOR_INK
        strokePaint.strokeWidth = strokeW

        if (isGirl) {
            when (avatarConfig.girlHair) {
                AvatarGirlHair.LONG_WAVY -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.94f, -r * 0.2f)
                    pathA.cubicTo(-r * 1.12f, r * 0.4f, -r * 1.05f, r * 1.04f, -r * 0.62f, r * 1.06f)
                    pathA.lineTo(r * 0.62f, r * 1.06f)
                    pathA.cubicTo(r * 1.05f, r * 1.04f, r * 1.12f, r * 0.4f, r * 0.94f, -r * 0.2f)
                    rectF.set(-r * 0.94f, -r * 0.16f - r * 0.94f, r * 0.94f, -r * 0.16f + r * 0.94f)
                    pathA.arcTo(rectF, 0f, -180f, false)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                AvatarGirlHair.BOB -> {
                    pathA.reset()
                    rectF.set(-r * 0.96f, -r * 0.14f - r * 0.96f, r * 0.96f, -r * 0.14f + r * 0.96f)
                    pathA.arcTo(rectF, 155f, 230f, true)
                    pathA.quadTo(r * 1.02f, r * 0.68f, r * 0.72f, r * 0.80f)
                    pathA.lineTo(-r * 0.72f, r * 0.80f)
                    pathA.quadTo(-r * 1.02f, r * 0.68f, -r * 0.96f, -r * 0.14f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                AvatarGirlHair.PONYTAIL -> {
                    pathA.reset()
                    pathA.moveTo(r * 0.46f, -r * 0.76f)
                    pathA.cubicTo(r * 1.24f, -r * 0.92f, r * 1.28f, -r * 0.02f, r * 0.88f, r * 0.34f)
                    pathA.quadTo(r * 0.72f, r * 0.05f, r * 0.66f, -r * 0.45f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)

                    canvas.save()
                    canvas.translate(r * 0.56f, -r * 0.66f)
                    canvas.rotate(-28f)
                    rectF.set(-r * 0.13f, -r * 0.09f, r * 0.13f, r * 0.09f)
                    fillPaint.color = tierColor
                    canvas.drawOval(rectF, fillPaint)
                    canvas.drawOval(rectF, strokePaint)
                    canvas.restore()
                }
                AvatarGirlHair.BUNS -> {
                    for (i in 0..1) {
                        val side = if (i == 0) -1f else 1f
                        fillPaint.color = hairBase
                        canvas.drawCircle(side * r * 0.68f, -r * 0.78f, r * 0.30f, fillPaint)
                        canvas.drawCircle(side * r * 0.68f, -r * 0.78f, r * 0.30f, strokePaint)
                        fillPaint.color = tierColor
                        canvas.drawCircle(side * r * 0.68f, -r * 0.78f, r * 0.10f, fillPaint)
                    }
                }
                AvatarGirlHair.PIGTAILS -> {
                    for (i in 0..1) {
                        val side = if (i == 0) -1f else 1f
                        fillPaint.color = hairBase
                        pathA.reset()
                        pathA.moveTo(side * r * 0.78f, -r * 0.10f)
                        pathA.cubicTo(
                            side * r * 1.24f, r * 0.05f,
                            side * r * 1.22f, r * 0.75f,
                            side * r * 0.86f, r * 0.92f
                        )
                        pathA.quadTo(side * r * 0.68f, r * 0.58f, side * r * 0.72f, r * 0.12f)
                        pathA.close()
                        canvas.drawPath(pathA, fillPaint)
                        canvas.drawPath(pathA, strokePaint)

                        fillPaint.color = tierColor
                        canvas.drawCircle(side * r * 0.82f, -r * 0.05f, r * 0.10f, fillPaint)
                        canvas.drawCircle(side * r * 0.82f, -r * 0.05f, r * 0.10f, strokePaint)
                    }
                }
                AvatarGirlHair.BRAID -> {
                    for (idx in BRAID_LINKS_X.indices) {
                        fillPaint.color = hairBase
                        val bx = r * BRAID_LINKS_X[idx]
                        val by = r * BRAID_LINKS_Y[idx]
                        val br = r * BRAID_LINKS_R[idx]
                        canvas.drawCircle(bx, by, br, fillPaint)
                        canvas.drawCircle(bx, by, br, strokePaint)
                    }
                    fillPaint.color = tierColor
                    rectF.set(r * 0.68f, r * 0.88f, r * 0.88f, r * 1.00f)
                    canvas.drawOval(rectF, fillPaint)
                    canvas.drawOval(rectF, strokePaint)
                }
                AvatarGirlHair.CURLY_HALO -> {
                    val puffs = 11
                    for (i in 0 until puffs) {
                        val ang = PI * 0.95 + (i.toDouble() / (puffs - 1)) * PI * 1.1
                        val px = (cos(ang) * r * 0.92f).toFloat()
                        val py = -r * 0.05f + (sin(ang) * r * 0.92f).toFloat()
                        canvas.drawCircle(px, py, r * 0.30f, fillPaint)
                        canvas.drawCircle(px, py, r * 0.30f, strokePaint)
                    }
                }
                AvatarGirlHair.PIXIE -> Unit
            }
        } else if (avatarConfig.boyHair == AvatarBoyHair.CURLY) {
            for (i in 0..6) {
                val ang = PI * 1.08 + (i / 6.0) * PI * 0.84
                val px = (cos(ang) * r * 0.82f).toFloat()
                val py = -r * 0.12f + (sin(ang) * r * 0.84f).toFloat()
                canvas.drawCircle(px, py, r * 0.26f, fillPaint)
                canvas.drawCircle(px, py, r * 0.26f, strokePaint)
            }
        }

        // 2. Semantic collar at bottom
        pathA.reset()
        rectF.set(-r * 0.48f, r * 0.94f - r * 0.22f, r * 0.48f, r * 0.94f + r * 0.22f)
        pathA.arcTo(rectF, 180f, 180f, true)
        pathA.close()
        fillPaint.color = tierColor
        canvas.drawPath(pathA, fillPaint)
        canvas.drawPath(pathA, strokePaint)

        // 3. Ears
        val earW = when (avatarConfig.faceShape) {
            AvatarFaceShape.CHUBBY -> r * 0.88f
            AvatarFaceShape.SQUARE -> r * 0.84f
            else -> r * 0.82f
        }
        strokePaint.strokeWidth = strokeW * 0.85f
        for (i in 0..1) {
            val side = if (i == 0) -1f else 1f
            canvas.save()
            canvas.translate(side * earW, r * 0.06f)
            canvas.rotate(side * 7f)
            rectF.set(-r * 0.13f, -r * 0.18f, r * 0.13f, r * 0.18f)
            fillPaint.color = toneShadow
            canvas.drawOval(rectF, fillPaint)
            canvas.drawOval(rectF, strokePaint)
            canvas.restore()
        }

        // 4. Head shape + chin cel shadow + tier 2 flush
        traceFaceStructurePath(pathA, r, avatarConfig.faceShape)
        fillPaint.color = toneBase
        canvas.drawPath(pathA, fillPaint)

        canvas.save()
        canvas.clipPath(pathA)
        fillPaint.color = withAlpha(toneShadow, 0.42f)
        rectF.set(-r * 0.95f, r * 0.92f - r * 0.32f, r * 0.95f, r * 0.92f + r * 0.32f)
        canvas.drawOval(rectF, fillPaint)
        if (tier == 2) {
            fillPaint.color = withAlpha(COLOR_TIER_2, 0.22f)
            canvas.drawRect(-r, -r, r, r, fillPaint)
        }
        canvas.restore()

        strokePaint.color = COLOR_INK
        strokePaint.strokeWidth = strokeW
        canvas.drawPath(pathA, strokePaint)
    }

    private fun traceFaceStructurePath(path: Path, r: Float, shape: AvatarFaceShape) {
        path.reset()
        when (shape) {
            AvatarFaceShape.OVAL -> {
                rectF.set(-r * 0.78f, r * 0.04f - r * 0.89f, r * 0.78f, r * 0.04f + r * 0.89f)
                path.addOval(rectF, Path.Direction.CW)
            }
            AvatarFaceShape.CHUBBY -> {
                path.moveTo(0f, -r * 0.80f)
                path.cubicTo(r * 0.78f, -r * 0.80f, r * 0.96f, -r * 0.02f, r * 0.90f, r * 0.44f)
                path.quadTo(r * 0.75f, r * 0.88f, 0f, r * 0.88f)
                path.quadTo(-r * 0.75f, r * 0.88f, -r * 0.90f, r * 0.44f)
                path.cubicTo(-r * 0.96f, -r * 0.02f, -r * 0.78f, -r * 0.80f, 0f, -r * 0.80f)
                path.close()
            }
            AvatarFaceShape.DIAMOND -> {
                path.moveTo(0f, -r * 0.86f)
                path.quadTo(r * 0.56f, -r * 0.80f, r * 0.86f, r * 0.02f)
                path.quadTo(r * 0.56f, r * 0.74f, 0f, r * 0.92f)
                path.quadTo(-r * 0.56f, r * 0.74f, -r * 0.86f, r * 0.02f)
                path.quadTo(-r * 0.56f, -r * 0.80f, 0f, -r * 0.86f)
                path.close()
            }
            AvatarFaceShape.SQUARE -> {
                path.moveTo(0f, -r * 0.82f)
                path.cubicTo(r * 0.78f, -r * 0.82f, r * 0.86f, -r * 0.15f, r * 0.78f, r * 0.44f)
                path.quadTo(r * 0.72f, r * 0.86f, 0f, r * 0.88f)
                path.quadTo(-r * 0.72f, r * 0.86f, -r * 0.78f, r * 0.44f)
                path.cubicTo(-r * 0.86f, -r * 0.15f, -r * 0.78f, -r * 0.82f, 0f, -r * 0.82f)
                path.close()
            }
            AvatarFaceShape.HEART -> {
                path.moveTo(0f, -r * 0.82f)
                path.cubicTo(r * 0.88f, -r * 0.80f, r * 0.88f, r * 0.05f, r * 0.56f, r * 0.54f)
                path.quadTo(r * 0.25f, r * 0.90f, 0f, r * 0.92f)
                path.quadTo(-r * 0.25f, r * 0.90f, -r * 0.56f, r * 0.54f)
                path.cubicTo(-r * 0.88f, r * 0.05f, -r * 0.88f, -r * 0.80f, 0f, -r * 0.82f)
                path.close()
            }
            AvatarFaceShape.ROUND -> {
                rectF.set(-r * 0.84f, r * 0.04f - r * 0.84f, r * 0.84f, r * 0.04f + r * 0.84f)
                path.addOval(rectF, Path.Direction.CW)
            }
        }
    }

    private fun drawSkinOverlay(
        canvas: Canvas,
        r: Float,
        spec: WatcherSkinSpec,
        pal: SkinPalette,
        tier: Int,
        avatarConfig: WatcherAvatarConfig,
        optimized: Boolean
    ) {
        when (spec.id) {
            WatcherSkinId.CLASSIC_ORB -> if (!optimized) {
                fillPaint.color = withAlpha(Color.WHITE, 0.22f)
                canvas.save()
                canvas.translate(-r * 0.24f, -r * 0.54f)
                canvas.rotate(-20f)
                rectF.set(-r * 0.34f, -r * 0.14f, r * 0.34f, r * 0.14f)
                canvas.drawOval(rectF, fillPaint)
                canvas.restore()
            }
            WatcherSkinId.FROSTED_GLASS -> if (!optimized) {
                strokePaint.color = withAlpha(Color.WHITE, 0.45f)
                strokePaint.strokeWidth = (r * 0.04f).coerceAtLeast(1f)
                rectF.set(-r * 0.84f, -r * 0.84f, r * 0.84f, r * 0.84f)
                canvas.drawArc(rectF, 202f, 90f, false, strokePaint)
            }
            WatcherSkinId.BOY_AVATAR -> drawHumanHairFront(canvas, r, tier, avatarConfig, isGirl = false, optimized = optimized)
            WatcherSkinId.GIRL_AVATAR -> drawHumanHairFront(canvas, r, tier, avatarConfig, isGirl = true, optimized = optimized)
            else -> Unit
        }
    }

    private fun drawHumanHairFront(
        canvas: Canvas,
        r: Float,
        tier: Int,
        avatarConfig: WatcherAvatarConfig,
        isGirl: Boolean,
        optimized: Boolean
    ) {
        val toneShadow = argb(avatarConfig.skinTone.shadowHex)
        val hairBase = argb(avatarConfig.hairColor.baseHex)
        val hairHi = argb(avatarConfig.hairColor.hiHex)
        val tierColor = when (tier) {
            2 -> COLOR_TIER_2
            1 -> COLOR_TIER_1
            else -> COLOR_TIER_0
        }
        val strokeW = (r * 0.042f).coerceAtLeast(1.5f)

        // Optional face features
        when (avatarConfig.faceFeature) {
            AvatarFaceFeature.FRECKLES -> {
                fillPaint.color = withAlpha(toneShadow, 0.85f)
                val dotR = (r * 0.028f).coerceAtLeast(1.2f)
                for (i in FRECKLE_X.indices) {
                    canvas.drawCircle(FRECKLE_X[i] * r, FRECKLE_Y[i] * r, dotR, fillPaint)
                }
            }
            AvatarFaceFeature.ROUND_GLASSES -> {
                strokePaint.color = COLOR_INK
                strokePaint.strokeWidth = (r * 0.055f).coerceAtLeast(1.8f)
                val ey = r * 0.02f
                val exOff = r * 0.28f
                val gr = r * 0.23f
                canvas.drawCircle(-exOff, ey, gr, strokePaint)
                canvas.drawCircle(exOff, ey, gr, strokePaint)
                pathA.reset()
                pathA.moveTo(-exOff + gr, ey)
                pathA.quadTo(0f, ey - r * 0.05f, exOff - gr, ey)
                canvas.drawPath(pathA, strokePaint)
            }
            AvatarFaceFeature.SQUARE_GLASSES -> {
                strokePaint.color = COLOR_INK
                strokePaint.strokeWidth = (r * 0.055f).coerceAtLeast(1.8f)
                val ey = r * 0.02f
                val exOff = r * 0.28f
                val gw = r * 0.44f
                val gh = r * 0.36f
                val corner = r * 0.09f
                rectF.set(-exOff - gw / 2f, ey - gh / 2f, -exOff + gw / 2f, ey + gh / 2f)
                canvas.drawRoundRect(rectF, corner, corner, strokePaint)
                rectF.set(exOff - gw / 2f, ey - gh / 2f, exOff + gw / 2f, ey + gh / 2f)
                canvas.drawRoundRect(rectF, corner, corner, strokePaint)
                canvas.drawLine(-exOff + gw / 2f, ey - r * 0.03f, exOff - gw / 2f, ey - r * 0.03f, strokePaint)
            }
            else -> Unit
        }

        // Front hair (bangs strictly above -0.48f * r so animated brows never collide!)
        fillPaint.color = hairBase
        strokePaint.color = COLOR_INK
        strokePaint.strokeWidth = strokeW

        if (!isGirl) {
            when (avatarConfig.boyHair) {
                AvatarBoyHair.BEANIE -> {
                    fillPaint.color = tierColor
                    pathA.reset()
                    rectF.set(-r * 0.84f, -r * 0.44f - r * 0.84f, r * 0.84f, -r * 0.44f + r * 0.84f)
                    pathA.arcTo(rectF, 180f, 180f, true)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)

                    canvas.drawCircle(0f, -r * 1.24f, r * 0.14f, fillPaint)
                    canvas.drawCircle(0f, -r * 1.24f, r * 0.14f, strokePaint)

                    fillPaint.color = COLOR_BEANIE_CUFF
                    rectF.set(-r * 0.86f, -r * 0.62f, r * 0.86f, -r * 0.40f)
                    canvas.drawRoundRect(rectF, r * 0.10f, r * 0.10f, fillPaint)
                    canvas.drawRoundRect(rectF, r * 0.10f, r * 0.10f, strokePaint)
                }
                AvatarBoyHair.BUZZ -> {
                    pathA.reset()
                    rectF.set(-r * 0.84f, -r * 0.06f - r * 0.84f, r * 0.84f, -r * 0.06f + r * 0.84f)
                    pathA.arcTo(rectF, 202f, 136f, true)
                    pathA.quadTo(r * 0.48f, -r * 0.64f, 0f, -r * 0.64f)
                    pathA.quadTo(-r * 0.48f, -r * 0.64f, -r * 0.78f, -r * 0.36f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                AvatarBoyHair.QUIFF -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.82f, -r * 0.22f)
                    pathA.cubicTo(-r * 0.90f, -r * 0.88f, -r * 0.35f, -r * 1.18f, r * 0.32f, -r * 1.12f)
                    pathA.cubicTo(r * 0.88f, -r * 1.06f, r * 0.96f, -r * 0.56f, r * 0.82f, -r * 0.22f)
                    pathA.quadTo(r * 0.48f, -r * 0.54f, 0f, -r * 0.56f)
                    pathA.quadTo(-r * 0.48f, -r * 0.54f, -r * 0.82f, -r * 0.22f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                AvatarBoyHair.CURTAINS -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.88f, -r * 0.04f)
                    rectF.set(-r * 0.88f, -r * 0.18f - r * 0.88f, r * 0.88f, -r * 0.18f + r * 0.88f)
                    pathA.arcTo(rectF, 180f, 180f, false)
                    pathA.lineTo(r * 0.88f, -r * 0.04f)
                    pathA.quadTo(r * 0.78f, -r * 0.48f, r * 0.08f, -r * 0.52f)
                    pathA.lineTo(0f, -r * 0.68f)
                    pathA.lineTo(-r * 0.08f, -r * 0.52f)
                    pathA.quadTo(-r * 0.78f, -r * 0.48f, -r * 0.88f, -r * 0.04f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                AvatarBoyHair.SPIKY -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.84f, -r * 0.22f)
                    pathA.quadTo(-r * 0.90f, -r * 0.68f, -r * 0.62f, -r * 0.84f)
                    pathA.lineTo(-r * 0.42f, -r * 1.06f)
                    pathA.lineTo(-r * 0.16f, -r * 0.88f)
                    pathA.lineTo(r * 0.06f, -r * 1.12f)
                    pathA.lineTo(r * 0.28f, -r * 0.88f)
                    pathA.lineTo(r * 0.54f, -r * 1.02f)
                    pathA.lineTo(r * 0.66f, -r * 0.78f)
                    pathA.quadTo(r * 0.90f, -r * 0.62f, r * 0.84f, -r * 0.22f)
                    pathA.quadTo(r * 0.42f, -r * 0.56f, 0f, -r * 0.52f)
                    pathA.quadTo(-r * 0.42f, -r * 0.56f, -r * 0.84f, -r * 0.22f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                AvatarBoyHair.SIDE_PART -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.84f, -r * 0.18f)
                    pathA.cubicTo(-r * 0.92f, -r * 0.95f, r * 0.45f, -r * 1.06f, r * 0.82f, -r * 0.58f)
                    pathA.quadTo(r * 0.92f, -r * 0.32f, r * 0.84f, -r * 0.18f)
                    pathA.quadTo(r * 0.38f, -r * 0.54f, -r * 0.10f, -r * 0.48f)
                    pathA.quadTo(-r * 0.56f, -r * 0.45f, -r * 0.84f, -r * 0.18f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                AvatarBoyHair.CURLY -> {
                    for (i in BOY_CURLS_X.indices) {
                        canvas.drawCircle(r * BOY_CURLS_X[i], r * BOY_CURLS_Y[i], r * BOY_CURLS_R[i], fillPaint)
                        canvas.drawCircle(r * BOY_CURLS_X[i], r * BOY_CURLS_Y[i], r * BOY_CURLS_R[i], strokePaint)
                    }
                }
                AvatarBoyHair.FRINGE -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.84f, -r * 0.20f)
                    rectF.set(-r * 0.86f, -r * 0.22f - r * 0.86f, r * 0.86f, -r * 0.22f + r * 0.86f)
                    pathA.arcTo(rectF, 180f, 180f, false)
                    pathA.lineTo(r * 0.84f, -r * 0.20f)
                    pathA.lineTo(r * 0.58f, -r * 0.52f)
                    pathA.lineTo(r * 0.34f, -r * 0.42f)
                    pathA.lineTo(r * 0.12f, -r * 0.54f)
                    pathA.lineTo(-r * 0.08f, -r * 0.42f)
                    pathA.lineTo(-r * 0.36f, -r * 0.54f)
                    pathA.lineTo(-r * 0.60f, -r * 0.44f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
            }
        } else {
            when (avatarConfig.girlHair) {
                AvatarGirlHair.CURLY_HALO -> {
                    for (i in GIRL_CURLS_X.indices) {
                        canvas.drawCircle(r * GIRL_CURLS_X[i], r * GIRL_CURLS_Y[i], r * GIRL_CURLS_R[i], fillPaint)
                        canvas.drawCircle(r * GIRL_CURLS_X[i], r * GIRL_CURLS_Y[i], r * GIRL_CURLS_R[i], strokePaint)
                    }
                }
                AvatarGirlHair.PIXIE -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.82f, -r * 0.12f)
                    pathA.cubicTo(-r * 0.92f, -r * 0.88f, r * 0.20f, -r * 1.06f, r * 0.78f, -r * 0.66f)
                    pathA.quadTo(r * 0.90f, -r * 0.35f, r * 0.82f, -r * 0.12f)
                    pathA.quadTo(r * 0.45f, -r * 0.56f, -r * 0.12f, -r * 0.52f)
                    pathA.quadTo(-r * 0.52f, -r * 0.46f, -r * 0.82f, -r * 0.12f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
                else -> {
                    pathA.reset()
                    pathA.moveTo(-r * 0.84f, -r * 0.12f)
                    rectF.set(-r * 0.86f, -r * 0.18f - r * 0.86f, r * 0.86f, -r * 0.18f + r * 0.86f)
                    pathA.arcTo(rectF, 180f, 180f, false)
                    pathA.lineTo(r * 0.84f, -r * 0.12f)
                    pathA.quadTo(r * 0.48f, -r * 0.52f, r * 0.04f, -r * 0.52f)
                    pathA.quadTo(-r * 0.08f, -r * 0.62f, -r * 0.14f, -r * 0.50f)
                    pathA.quadTo(-r * 0.52f, -r * 0.50f, -r * 0.84f, -r * 0.12f)
                    pathA.close()
                    canvas.drawPath(pathA, fillPaint)
                    canvas.drawPath(pathA, strokePaint)
                }
            }
        }

        if (avatarConfig.faceFeature == AvatarFaceFeature.HEADBAND &&
            (isGirl || avatarConfig.boyHair != AvatarBoyHair.BEANIE)
        ) {
            strokePaint.color = tierColor
            strokePaint.strokeWidth = (r * 0.12f).coerceAtLeast(3f)
            rectF.set(-r * 0.84f, -r * 0.14f - r * 0.84f, r * 0.84f, -r * 0.14f + r * 0.84f)
            canvas.drawArc(rectF, 205f, 130f, false, strokePaint)
        }

        if (!optimized && (isGirl || avatarConfig.boyHair != AvatarBoyHair.BEANIE)) {
            strokePaint.color = hairHi
            strokePaint.strokeWidth = (r * 0.045f).coerceAtLeast(1.5f)
            rectF.set(-r * 0.68f, -r * 0.22f - r * 0.68f, r * 0.68f, -r * 0.22f + r * 0.68f)
            canvas.drawArc(rectF, 212f, 54f, false, strokePaint)
        }
    }

    private fun drawUniversalFace(
        canvas: Canvas,
        r: Float,
        pal: SkinPalette,
        eyeStyle: EyeStyle,
        pose: WatcherPose,
        fb: FaceBox,
        gazeX: Float,
        gazeY: Float,
        blinkOpenness: Float,
        scrollBrowLift: Float,
        timeSec: Float,
        optimized: Boolean,
        isStartled: Boolean
    ) {
        val startleBoost = if (isStartled) 0.16f else 0f

        // Cheek blush
        if (pose.blush > 0.04f) {
            fillPaint.color = withAlpha(pal.blush, 0.36f * pose.blush.coerceIn(0f, 1f))
            for (i in 0..1) {
                val side = if (i == 0) -1f else 1f
                rectF.set(
                    side * r * 0.52f - r * 0.16f,
                    r * 0.22f - r * 0.09f,
                    side * r * 0.52f + r * 0.16f,
                    r * 0.22f + r * 0.09f
                )
                canvas.drawOval(rectF, fillPaint)
            }
        }

        val eyeOffsetX = r * 0.365f * fb.eyeSpread
        val eyeCenterY = -r * 0.085f
        val baseRx = r * 0.255f * fb.eyeScale * (pose.eyeScaleX + startleBoost * 0.7f)
        val baseRy = r * 0.315f * fb.eyeScale * (pose.eyeScaleY + startleBoost)

        for (i in 0..1) {
            val side = if (i == 0) -1f else 1f
            val ex = side * eyeOffsetX
            val squint = if (side < 0f) pose.leftSquint else pose.rightSquint

            if (!isStartled && pose.eyeMode == EyeMode.CLOSED_SLEEP) {
                drawSleepingEye(canvas, ex, eyeCenterY, baseRx, pal, eyeStyle)
            } else if (!isStartled && pose.eyeMode == EyeMode.SQUEEZE) {
                drawSqueezedEye(canvas, ex, eyeCenterY, baseRx, side, pal, eyeStyle)
            } else {
                val openness = (blinkOpenness * (1f - squint * 0.6f)).coerceIn(0.06f, 1.15f)
                val ry = (baseRy * openness).coerceAtLeast(1.2f)
                drawSculptedEye(
                    canvas = canvas,
                    ex = ex,
                    ey = eyeCenterY,
                    rx = baseRx,
                    ry = ry,
                    side = side,
                    pal = pal,
                    eyeStyle = eyeStyle,
                    pose = pose,
                    gazeX = gazeX,
                    gazeY = gazeY,
                    timeSec = timeSec,
                    isStartled = isStartled
                )
            }

            // Under-eye tired bags
            if (pose.eyeBags > 0.12f) {
                strokePaint.color = withAlpha(pal.ink, 0.36f * pose.eyeBags.coerceIn(0f, 1f))
                strokePaint.strokeWidth = (baseRx * 0.11f).coerceAtLeast(1.2f)
                val bagY = eyeCenterY + baseRy * 0.96f
                pathA.reset()
                pathA.moveTo(ex - baseRx * 0.78f, bagY)
                pathA.quadTo(ex, bagY + baseRx * 0.36f, ex + baseRx * 0.78f, bagY)
                canvas.drawPath(pathA, strokePaint)
            }
        }

        drawBrows(canvas, r, eyeOffsetX, eyeCenterY, baseRy, pal, pose, scrollBrowLift)
        drawMouth(canvas, r, pal, eyeStyle, pose, fb.mouthOffsetY, timeSec, isStartled)
        drawReactions(canvas, r, pal, pose, timeSec, optimized)
    }

    private fun drawSleepingEye(
        canvas: Canvas,
        ex: Float,
        ey: Float,
        rx: Float,
        pal: SkinPalette,
        eyeStyle: EyeStyle
    ) {
        strokePaint.color = if (eyeStyle.ledGlow) pal.sclera else pal.ink
        strokePaint.strokeWidth = (rx * 0.19f).coerceAtLeast(2f)
        val cy = ey + rx * 0.12f
        pathA.reset()
        pathA.moveTo(ex - rx * 0.92f, cy - rx * 0.08f)
        pathA.quadTo(ex, cy + rx * 0.42f, ex + rx * 0.92f, cy - rx * 0.08f)
        canvas.drawPath(pathA, strokePaint)

        strokePaint.strokeWidth = (rx * 0.11f).coerceAtLeast(1.2f)
        for (i in -1..1) {
            val lx = i * 0.45f
            val bx = ex + rx * lx
            val by = cy + rx * (0.16f - abs(lx) * 0.15f)
            canvas.drawLine(bx, by, bx + lx * rx * 0.15f, by + rx * 0.16f, strokePaint)
        }
    }

    private fun drawSqueezedEye(
        canvas: Canvas,
        ex: Float,
        ey: Float,
        rx: Float,
        side: Float,
        pal: SkinPalette,
        eyeStyle: EyeStyle
    ) {
        strokePaint.color = if (eyeStyle.ledGlow) pal.sclera else pal.ink
        strokePaint.strokeWidth = (rx * 0.21f).coerceAtLeast(2.2f)
        val tipX = ex - side * rx * 0.45f
        val outerX = ex + side * rx * 0.65f
        pathA.reset()
        pathA.moveTo(outerX, ey - rx * 0.42f)
        pathA.lineTo(tipX, ey)
        pathA.lineTo(outerX, ey + rx * 0.42f)
        canvas.drawPath(pathA, strokePaint)
    }

    private fun drawSculptedEye(
        canvas: Canvas,
        ex: Float,
        ey: Float,
        rx: Float,
        ry: Float,
        side: Float,
        pal: SkinPalette,
        eyeStyle: EyeStyle,
        pose: WatcherPose,
        gazeX: Float,
        gazeY: Float,
        timeSec: Float,
        isStartled: Boolean
    ) {
        val useSclera = eyeStyle.useSclera
        if (ry <= rx * 0.26f) {
            strokePaint.color = if (useSclera) pal.ink else pal.sclera
            strokePaint.strokeWidth = (rx * 0.19f).coerceAtLeast(1.8f)
            pathA.reset()
            pathA.moveTo(ex - rx * 0.90f, ey)
            pathA.quadTo(ex, ey + rx * 0.28f, ex + rx * 0.90f, ey)
            canvas.drawPath(pathA, strokePaint)
            return
        }

        val upperCover = if (isStartled) 0f else pose.upperLid
        val lowerCover = if (isStartled) 0f else pose.lowerLid
        val lidAngle = pose.upperLidAngle

        val topDrop = upperCover.coerceIn(0f, 0.74f) * ry * 1.42f
        val botLift = lowerCover.coerceIn(0f, 0.50f) * ry * 1.12f
        val tilt = -sin(lidAngle) * rx * 0.52f * side

        val leftX = ex - rx
        val rightX = ex + rx
        val topBaseY = ey - ry * 0.22f + topDrop * 0.52f
        val topCtrlY = ey - ry * 1.30f + topDrop * 1.52f
        val botCtrlY = ey + ry * 1.30f - botLift * 1.70f
        val botEdgeY = ey + ry * 0.18f - botLift * 0.32f
        val safeTopLeftY = minOf(botEdgeY - ry * 0.18f, topBaseY - tilt)
        val safeTopRightY = minOf(botEdgeY - ry * 0.18f, topBaseY + tilt)
        val midBotY = maxOf(topBaseY + ry * 0.24f, botCtrlY * 0.76f + ey * 0.24f)

        val isPureEllipse = upperCover < 0.05f && lowerCover < 0.08f
        pathA.reset()
        if (isPureEllipse) {
            rectF.set(ex - rx, ey - ry, ex + rx, ey + ry)
            pathA.addOval(rectF, Path.Direction.CW)
        } else {
            pathA.moveTo(leftX, safeTopLeftY)
            pathA.quadTo(ex, topCtrlY, rightX, safeTopRightY)
            pathA.cubicTo(
                rightX, maxOf(safeTopRightY + ry * 0.10f, midBotY),
                ex + rx * 0.45f, midBotY,
                ex, midBotY
            )
            pathA.cubicTo(
                ex - rx * 0.45f, midBotY,
                leftX, maxOf(safeTopLeftY + ry * 0.10f, midBotY),
                leftX, safeTopLeftY
            )
            pathA.close()
        }

        fillPaint.color = if (useSclera) pal.sclera else withAlpha(pal.sclera, 0.18f)
        canvas.drawPath(pathA, fillPaint)

        // Clip iris & pupil inside sculpted eye aperture
        canvas.save()
        canvas.clipPath(pathA)

        val visCenterY = ey + (topDrop - botLift) * 0.30f
        val visHalfH = maxOf(ry * 0.38f, ry - (topDrop + botLift) * 0.42f)
        val pupilScaleAdjust = (visHalfH / (ry * 0.85f)).coerceIn(0.72f, 1.0f)
        val pupilR = rx * 0.54f * pose.pupilScale * pupilScaleAdjust
        val maxShiftX = maxOf(0f, rx - pupilR * 0.75f)
        val maxShiftY = maxOf(0f, visHalfH - pupilR * 0.72f)
        val px = ex + gazeX.coerceIn(-1f, 1f) * maxShiftX
        val py = visCenterY + gazeY.coerceIn(-1f, 1f) * maxShiftY

        when (pose.pupilType) {
            PupilType.SPIRAL -> drawSpiralPupil(canvas, px, py, pupilR * 0.90f, side, pal, timeSec)
            PupilType.HEART -> drawHeartPupil(canvas, px, py, pupilR * 0.88f, pal, useSclera)
            PupilType.ROUND, PupilType.SPARKLE -> {
                if (useSclera && pal.iris != pal.pupil) {
                    fillPaint.color = pal.iris
                    canvas.drawCircle(px, py, pupilR * 1.12f, fillPaint)
                }
                fillPaint.color = if (useSclera) pal.pupil else pal.sclera
                canvas.drawCircle(px, py, pupilR * (if (useSclera) 0.86f else 0.96f), fillPaint)

                val glintR = (pupilR * 0.28f).coerceAtLeast(1f)
                fillPaint.color = if (useSclera) Color.WHITE else withAlpha(Color.WHITE, 0.85f)
                canvas.drawCircle(px - pupilR * 0.28f, py - pupilR * 0.28f, glintR, fillPaint)
                if (pose.pupilType == PupilType.SPARKLE) {
                    canvas.drawCircle(px + pupilR * 0.28f, py + pupilR * 0.26f, glintR * 0.58f, fillPaint)
                }
            }
        }
        canvas.restore()

        if (useSclera) {
            val strongBorder = eyeStyle.scleraOutline
            strokePaint.color = if (strongBorder) pal.ink else withAlpha(pal.ink, 0.14f)
            strokePaint.strokeWidth = if (strongBorder) (rx * 0.11f).coerceAtLeast(1.4f) else (rx * 0.06f).coerceAtLeast(0.8f)
            canvas.drawPath(pathA, strokePaint)
        }

        if (!isPureEllipse && upperCover > 0.12f) {
            strokePaint.color = if (useSclera) pal.ink else pal.sclera
            strokePaint.strokeWidth = (rx * 0.13f).coerceAtLeast(1.4f)
            pathB.reset()
            pathB.moveTo(leftX, safeTopLeftY)
            pathB.quadTo(ex, topCtrlY, rightX, safeTopRightY)
            canvas.drawPath(pathB, strokePaint)
        }
    }

    private fun drawSpiralPupil(
        canvas: Canvas,
        px: Float,
        py: Float,
        radius: Float,
        side: Float,
        pal: SkinPalette,
        timeSec: Float
    ) {
        canvas.save()
        canvas.translate(px, py)
        canvas.rotate((timeSec * 6.5f * side * 180f / PI.toFloat()))
        strokePaint.color = pal.pupil
        strokePaint.strokeWidth = (radius * 0.22f).coerceAtLeast(1.4f)
        pathB.reset()
        val turns = 2.4f
        val steps = 30
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val ang = t * PI.toFloat() * 2f * turns
            val rad = t * radius * 0.95f
            val sx = cos(ang) * rad
            val sy = sin(ang) * rad
            if (i == 0) pathB.moveTo(sx, sy) else pathB.lineTo(sx, sy)
        }
        canvas.drawPath(pathB, strokePaint)
        canvas.restore()
    }

    private fun drawHeartPupil(
        canvas: Canvas,
        px: Float,
        py: Float,
        s: Float,
        pal: SkinPalette,
        useSclera: Boolean
    ) {
        canvas.save()
        canvas.translate(px, py + s * 0.10f)
        fillPaint.color = if (useSclera) COLOR_HEART_RED else pal.sclera
        pathB.reset()
        pathB.moveTo(0f, s * 0.65f)
        pathB.cubicTo(-s * 1.15f, -s * 0.05f, -s * 0.60f, -s * 0.95f, 0f, -s * 0.30f)
        pathB.cubicTo(s * 0.60f, -s * 0.95f, s * 1.15f, -s * 0.05f, 0f, s * 0.65f)
        pathB.close()
        canvas.drawPath(pathB, fillPaint)

        fillPaint.color = withAlpha(Color.WHITE, 0.85f)
        canvas.drawCircle(-s * 0.35f, -s * 0.35f, s * 0.16f, fillPaint)
        canvas.restore()
    }

    private fun drawBrows(
        canvas: Canvas,
        r: Float,
        eyeOffsetX: Float,
        eyeCenterY: Float,
        baseRy: Float,
        pal: SkinPalette,
        pose: WatcherPose,
        scrollBrowLift: Float
    ) {
        strokePaint.color = pal.brow
        strokePaint.strokeWidth = (r * 0.10f).coerceAtLeast(2.0f)

        for (i in 0..1) {
            val side = if (i == 0) -1f else 1f
            val bx = side * eyeOffsetX
            val asym = if (side < 0f) pose.browLeftOffset else pose.browRightOffset
            val by = eyeCenterY - baseRy - r * 0.10f + (pose.browY + asym + scrollBrowLift) * r * 0.15f
            val halfW = r * 0.21f
            val tiltY = side * pose.browTilt * r * 0.11f
            val arch = -pose.browCurve * r * 0.10f

            pathA.reset()
            pathA.moveTo(bx - halfW, by + tiltY)
            pathA.quadTo(bx, by + arch, bx + halfW, by - tiltY)
            canvas.drawPath(pathA, strokePaint)
        }
    }

    private fun drawMouth(
        canvas: Canvas,
        r: Float,
        pal: SkinPalette,
        eyeStyle: EyeStyle,
        pose: WatcherPose,
        mouthOffsetY: Float,
        timeSec: Float,
        isStartled: Boolean
    ) {
        val ledGlow = eyeStyle.ledGlow
        val strokeColor = if (ledGlow) pal.sclera else pal.ink
        val mx = pose.mouthShiftX * r * 0.14f
        val my = r * (0.43f + mouthOffsetY) + (if (isStartled) r * 0.04f else 0f)
        val hw = r * 0.33f * pose.mouthWidth
        val strokeW = (r * 0.118f).coerceAtLeast(2.2f)

        strokePaint.color = strokeColor
        strokePaint.strokeWidth = strokeW

        when {
            pose.mouthType == MouthType.O ||
                pose.mouthType == MouthType.YAWN ||
                (isStartled && pose.mouthOpen > 0.2f) -> {
                val yawnPulse = if (pose.mouthType == MouthType.YAWN) 0.8f + 0.25f * sin(timeSec * 2.1f) else 1f
                val rx = maxOf(r * 0.07f, hw * 0.74f)
                val ry = maxOf(
                    r * 0.08f,
                    r * 0.18f * (pose.mouthOpen + (if (isStartled) 0.35f else 0f)) * yawnPulse
                )
                fillPaint.color = if (ledGlow) withAlpha(pal.sclera, 0.28f) else pal.ink
                rectF.set(mx - rx, my - ry, mx + rx, my + ry)
                canvas.drawOval(rectF, fillPaint)
                if (ledGlow) canvas.drawOval(rectF, strokePaint)
            }

            pose.mouthType == MouthType.TEETH -> {
                val boxH = r * (0.19f + pose.mouthOpen * 0.16f)
                val topY = my - boxH * 0.48f
                val rad = boxH * 0.45f
                rectF.set(mx - hw, topY, mx + hw, topY + boxH)
                fillPaint.color = if (ledGlow) withAlpha(pal.sclera, 0.25f) else Color.WHITE
                canvas.drawRoundRect(rectF, rad, rad, fillPaint)
                strokePaint.strokeWidth = maxOf(1.6f, strokeW * 0.74f)
                canvas.drawRoundRect(rectF, rad, rad, strokePaint)

                strokePaint.strokeWidth = maxOf(1.2f, r * 0.042f)
                for (i in -1..1) {
                    val tx = i * 0.45f
                    canvas.drawLine(mx + hw * tx, topY + boxH * 0.10f, mx + hw * tx, topY + boxH * 0.90f, strokePaint)
                }
            }

            pose.mouthType == MouthType.WAVY || pose.mouthWobble > 0.35f -> {
                val amp = r * 0.058f * maxOf(0.4f, pose.mouthWobble)
                val phase = timeSec * (if (pose.energy > 1f) 8f else 3.5f)
                pathA.reset()
                val segs = 14
                for (i in 0..segs) {
                    val t = i.toFloat() / segs
                    val x = mx - hw + t * hw * 2f
                    val baseArc = sin(t * PI.toFloat()) * (-pose.mouthCurve * r * 0.12f)
                    val wave = sin(t * PI.toFloat() * 3f + phase) * amp
                    val y = my + baseArc + wave
                    if (i == 0) pathA.moveTo(x, y) else pathA.lineTo(x, y)
                }
                canvas.drawPath(pathA, strokePaint)
            }

            pose.mouthType == MouthType.GRIMACE -> {
                val curveY = -pose.mouthCurve * r * 0.22f
                pathA.reset()
                pathA.moveTo(mx - hw, my + r * 0.05f)
                pathA.quadTo(mx, my + curveY, mx + hw, my + r * 0.05f)
                canvas.drawPath(pathA, strokePaint)
            }

            pose.mouthType == MouthType.LAUGH || (pose.mouthOpen > 0.22f && pose.mouthCurve > 0.3f) -> {
                val isLaugh = pose.mouthType == MouthType.LAUGH
                val dip = maxOf(r * 0.24f, pose.mouthCurve * r * (if (isLaugh) 0.35f else 0.30f))
                val cornerY = my - r * 0.13f
                val topMidY = my - r * 0.05f
                val botY = my + dip * 0.88f

                pathA.reset()
                pathA.moveTo(mx - hw, cornerY)
                pathA.quadTo(mx, topMidY, mx + hw, cornerY)
                pathA.cubicTo(mx + hw * 1.04f, cornerY + dip * 0.65f, mx + hw * 0.52f, botY, mx, botY)
                pathA.cubicTo(mx - hw * 0.52f, botY, mx - hw * 1.04f, cornerY + dip * 0.65f, mx - hw, cornerY)
                pathA.close()

                fillPaint.color = if (ledGlow) withAlpha(pal.sclera, 0.25f) else COLOR_MOUTH_CAVITY
                canvas.drawPath(pathA, fillPaint)

                if (!ledGlow) {
                    canvas.save()
                    canvas.clipPath(pathA)
                    if (isLaugh) {
                        fillPaint.color = Color.WHITE
                        pathB.reset()
                        pathB.moveTo(mx - hw * 1.02f, cornerY - r * 0.02f)
                        pathB.quadTo(mx, topMidY + r * 0.11f, mx + hw * 1.02f, cornerY - r * 0.02f)
                        pathB.lineTo(mx + hw * 1.02f, cornerY - r * 0.15f)
                        pathB.lineTo(mx - hw * 1.02f, cornerY - r * 0.15f)
                        pathB.close()
                        canvas.drawPath(pathB, fillPaint)
                    }
                    fillPaint.color = COLOR_TONGUE_PINK
                    tmpRectF.set(
                        mx - hw * 0.52f,
                        botY + dip * 0.04f - dip * 0.42f,
                        mx + hw * 0.52f,
                        botY + dip * 0.04f + dip * 0.42f
                    )
                    canvas.drawOval(tmpRectF, fillPaint)
                    canvas.restore()
                }
                strokePaint.strokeWidth = maxOf(1.5f, strokeW * 0.52f)
                strokePaint.color = if (ledGlow) pal.sclera else COLOR_MOUTH_OUTLINE
                canvas.drawPath(pathA, strokePaint)
            }

            else -> {
                val ctrlY = my + pose.mouthCurve * r * 0.27f
                val endLift = -pose.mouthCurve * r * 0.05f
                pathA.reset()
                pathA.moveTo(mx - hw, my + endLift)
                pathA.quadTo(mx, ctrlY, mx + hw, my + endLift)
                canvas.drawPath(pathA, strokePaint)
            }
        }
    }

    private fun drawReactions(
        canvas: Canvas,
        r: Float,
        pal: SkinPalette,
        pose: WatcherPose,
        timeSec: Float,
        optimized: Boolean
    ) {
        // Sweat drop (skipped in Cheap / No-Bloom overlay mode)
        if (!optimized && pose.sweatDrop > 0.15f) {
            val dropBob = (timeSec * 1.6f) % 1f
            val sx = r * 0.72f
            val sy = -r * 0.42f + dropBob * r * 0.14f
            val s = r * 0.12f * pose.sweatDrop
            fillPaint.color = withAlpha(pal.accent, (pose.sweatDrop * (1f - dropBob * 0.35f)).coerceIn(0f, 1f))
            pathA.reset()
            pathA.moveTo(sx, sy - s * 1.2f)
            pathA.quadTo(sx + s * 0.9f, sy + s * 0.2f, sx, sy + s)
            pathA.quadTo(sx - s * 0.9f, sy + s * 0.2f, sx, sy - s * 1.2f)
            pathA.close()
            canvas.drawPath(pathA, fillPaint)
        }

        // Crisp high-contrast anger vein (retained even in optimized mode)
        if (pose.angerVein > 0.2f) {
            canvas.save()
            val pulse = if (optimized) 1f else 1f + sin(timeSec * 9f) * 0.14f
            canvas.translate(r * 0.66f, -r * 0.64f)
            canvas.scale(pulse, pulse)
            strokePaint.color = COLOR_ANGER_VEIN
            strokePaint.strokeWidth = (r * 0.065f).coerceAtLeast(1.8f)
            val v = r * 0.10f
            for (i in 0 until 4) {
                canvas.rotate(90f)
                pathA.reset()
                pathA.moveTo(v * 0.35f, v * 0.35f)
                pathA.quadTo(v * 0.45f, v * 0.90f, v * 0.95f, v * 0.95f)
                canvas.drawPath(pathA, strokePaint)
            }
            canvas.restore()
        }

        // Sparkles (skipped in Cheap / No-Bloom overlay mode)
        if (!optimized && pose.sparkles > 0.2f) {
            fillPaint.color = COLOR_SPARKLE_GOLD
            for (i in 0..1) {
                val spx = if (i == 0) -r * 0.78f else r * 0.80f
                val spy = if (i == 0) -r * 0.55f else -r * 0.48f
                val ph = if (i == 0) 0f else 2.1f
                val sc = (0.65f + 0.35f * sin(timeSec * 4.5f + ph)) * r * 0.12f * pose.sparkles
                pathA.reset()
                pathA.moveTo(spx, spy - sc)
                pathA.lineTo(spx + sc * 0.28f, spy - sc * 0.28f)
                pathA.lineTo(spx + sc, spy)
                pathA.lineTo(spx + sc * 0.28f, spy + sc * 0.28f)
                pathA.lineTo(spx, spy + sc)
                pathA.lineTo(spx - sc * 0.28f, spy + sc * 0.28f)
                pathA.lineTo(spx - sc, spy)
                pathA.lineTo(spx - sc * 0.28f, spy - sc * 0.28f)
                pathA.close()
                canvas.drawPath(pathA, fillPaint)
            }
        }

        // Floating Zzz (retained in optimized mode as static/crisp indicator, animated when non-optimized)
        if (pose.zzz > 0.25f) {
            textPaint.textSize = maxOf(9f, r * 0.24f)
            if (optimized) {
                textPaint.color = withAlpha(pal.ink, 0.85f * pose.zzz.coerceIn(0f, 1f))
                canvas.drawText("Z", r * 0.72f, -r * 0.42f, textPaint)
                textPaint.textSize = maxOf(7f, r * 0.18f)
                canvas.drawText("z", r * 0.90f, -r * 0.65f, textPaint)
            } else {
                for (i in 0..2) {
                    val cycle = (timeSec * 0.48f + i * 0.33f) % 1f
                    val alpha = (sin(cycle * PI.toFloat()) * pose.zzz * 0.90f).coerceIn(0f, 1f)
                    textPaint.color = withAlpha(pal.ink, alpha)
                    canvas.drawText(
                        if (i == 0) "Z" else "z",
                        r * 0.66f + cycle * r * 0.26f,
                        -r * 0.32f - cycle * r * 0.65f,
                        textPaint
                    )
                }
            }
        }
    }

    private fun buildRoundedPolygonPath(
        path: Path,
        ptsX: FloatArray,
        ptsY: FloatArray,
        n: Int,
        cornerRatio: Float
    ) {
        path.reset()
        for (i in 0 until n) {
            val prev = (i - 1 + n) % n
            val next = (i + 1) % n
            val cx = ptsX[i]
            val cy = ptsY[i]
            val p1x = cx + (ptsX[prev] - cx) * cornerRatio
            val p1y = cy + (ptsY[prev] - cy) * cornerRatio
            val p2x = cx + (ptsX[next] - cx) * cornerRatio
            val p2y = cy + (ptsY[next] - cy) * cornerRatio
            if (i == 0) path.moveTo(p1x, p1y) else path.lineTo(p1x, p1y)
            path.quadTo(cx, cy, p2x, p2y)
        }
        path.close()
    }

    private fun argb(hex: Long): Int = (0xFF000000L or (hex and 0x00FFFFFFL)).toInt()

    private fun withAlpha(color: Int, alpha: Float): Int {
        val a = (Color.alpha(color) * alpha.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    companion object {
        private const val COLOR_INK = 0xFF111318.toInt()
        private const val COLOR_OLED_VISOR = 0xFF080A0F.toInt()
        private const val COLOR_BEANIE_CUFF = 0xFF1E293B.toInt()
        private const val COLOR_HEART_RED = 0xFFE11D48.toInt()
        private const val COLOR_ANGER_VEIN = 0xFF7F1D1D.toInt()
        private const val COLOR_SPARKLE_GOLD = 0xFFFDE047.toInt()
        private const val COLOR_TIER_0 = 0xFF10B981.toInt()
        private const val COLOR_TIER_1 = 0xFFF59E0B.toInt()
        private const val COLOR_TIER_1_LIGHT = 0xFFFBBF24.toInt()
        private const val COLOR_TIER_2 = 0xFFEF4444.toInt()
        private const val COLOR_LIGHT_CORAL = 0xFFFCA5A5.toInt()
        private const val COLOR_TIKTOK_CYAN = 0xFF25F4EE.toInt()
        private const val COLOR_TIKTOK_PINK = 0xFFFE2C55.toInt()
        private const val COLOR_TIKTOK_ROSE = 0xFFFB7185.toInt()
        private const val COLOR_FOOTBALL_PATCH = 0xFF181A20.toInt()
        private const val COLOR_BASKETBALL_INK = 0xFF1C1917.toInt()
        private const val COLOR_CRICKET_RIDGE = 0x47824B16
        private const val COLOR_MOUTH_CAVITY = 0xFF220F14.toInt()
        private const val COLOR_MOUTH_OUTLINE = 0xFF181014.toInt()
        private const val COLOR_TONGUE_PINK = 0xFFFB7185.toInt()

        private val FOOTBALL_PATCH_X = floatArrayOf(0f, 0.88f, -0.88f, 0.62f, -0.62f)
        private val FOOTBALL_PATCH_Y = floatArrayOf(-0.92f, -0.32f, -0.32f, 0.78f, 0.78f)
        private val FOOTBALL_PATCH_R = floatArrayOf(0.28f, 0.26f, 0.26f, 0.26f, 0.26f)
        private val CRICKET_GRIP_Y = floatArrayOf(-0.90f, -0.78f, -0.66f, -0.54f)

        private val BRAID_LINKS_X = floatArrayOf(0.72f, 0.82f, 0.86f, 0.82f)
        private val BRAID_LINKS_Y = floatArrayOf(0.08f, 0.34f, 0.58f, 0.80f)
        private val BRAID_LINKS_R = floatArrayOf(0.18f, 0.17f, 0.15f, 0.13f)

        private val FRECKLE_X = floatArrayOf(-0.46f, -0.36f, -0.41f, 0.46f, 0.36f, 0.41f)
        private val FRECKLE_Y = floatArrayOf(0.20f, 0.24f, 0.28f, 0.20f, 0.24f, 0.28f)

        private val BOY_CURLS_X = floatArrayOf(-0.62f, -0.32f, 0.02f, 0.36f, 0.64f)
        private val BOY_CURLS_Y = floatArrayOf(-0.58f, -0.74f, -0.78f, -0.72f, -0.56f)
        private val BOY_CURLS_R = floatArrayOf(0.22f, 0.26f, 0.28f, 0.25f, 0.21f)

        private val GIRL_CURLS_X = floatArrayOf(-0.58f, -0.28f, 0.04f, 0.34f, 0.62f)
        private val GIRL_CURLS_Y = floatArrayOf(-0.62f, -0.74f, -0.76f, -0.72f, -0.60f)
        private val GIRL_CURLS_R = floatArrayOf(0.22f, 0.25f, 0.25f, 0.24f, 0.21f)
    }
}
