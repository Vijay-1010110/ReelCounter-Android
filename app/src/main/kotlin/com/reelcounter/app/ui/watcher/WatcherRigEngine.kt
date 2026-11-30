package com.reelcounter.app.ui.watcher

import com.reelcounter.app.domain.model.WatcherExpression
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

enum class EyeMode { OPEN, CLOSED_SLEEP, SQUEEZE }
enum class PupilType { ROUND, SPIRAL, HEART, SPARKLE }
enum class MouthType { ARC, O, WAVY, GRIMACE, TEETH, YAWN, LAUGH }

data class WatcherPose(
    var eyeScaleX: Float = 1.0f,
    var eyeScaleY: Float = 1.0f,
    var leftSquint: Float = 0.0f,
    var rightSquint: Float = 0.0f,
    var upperLid: Float = 0.0f,
    var lowerLid: Float = 0.0f,
    var upperLidAngle: Float = 0.0f,
    var eyeMode: EyeMode = EyeMode.OPEN,
    var eyeBags: Float = 0.0f,
    var pupilScale: Float = 1.0f,
    var pupilType: PupilType = PupilType.ROUND,
    var browY: Float = 0.0f,
    var browTilt: Float = 0.0f,
    var browCurve: Float = 0.25f,
    var browLeftOffset: Float = 0.0f,
    var browRightOffset: Float = 0.0f,
    var mouthWidth: Float = 1.0f,
    var mouthCurve: Float = 0.65f,
    var mouthOpen: Float = 0.0f,
    var mouthWobble: Float = 0.0f,
    var mouthShiftX: Float = 0.0f,
    var mouthType: MouthType = MouthType.ARC,
    var blush: Float = 0.0f,
    var sweatDrop: Float = 0.0f,
    var angerVein: Float = 0.0f,
    var steamPuff: Float = 0.0f,
    var sparkles: Float = 0.0f,
    var zzz: Float = 0.0f,
    var headDroop: Float = 0.0f,
    var sleepNod: Float = 0.0f,
    var jitter: Float = 0.0f,
    var energy: Float = 1.0f,
    var gazeX: Float = 0.0f,
    var gazeY: Float = 0.16f,
    var statusTier: Int = 0
) {
    fun copyFrom(other: WatcherPose) {
        eyeScaleX = other.eyeScaleX
        eyeScaleY = other.eyeScaleY
        leftSquint = other.leftSquint
        rightSquint = other.rightSquint
        upperLid = other.upperLid
        lowerLid = other.lowerLid
        upperLidAngle = other.upperLidAngle
        eyeMode = other.eyeMode
        eyeBags = other.eyeBags
        pupilScale = other.pupilScale
        pupilType = other.pupilType
        browY = other.browY
        browTilt = other.browTilt
        browCurve = other.browCurve
        browLeftOffset = other.browLeftOffset
        browRightOffset = other.browRightOffset
        mouthWidth = other.mouthWidth
        mouthCurve = other.mouthCurve
        mouthOpen = other.mouthOpen
        mouthWobble = other.mouthWobble
        mouthShiftX = other.mouthShiftX
        mouthType = other.mouthType
        blush = other.blush
        sweatDrop = other.sweatDrop
        angerVein = other.angerVein
        steamPuff = other.steamPuff
        sparkles = other.sparkles
        zzz = other.zzz
        headDroop = other.headDroop
        sleepNod = other.sleepNod
        jitter = other.jitter
        energy = other.energy
        gazeX = other.gazeX
        gazeY = other.gazeY
        statusTier = other.statusTier
    }
}

object WatcherExpressionPoses {
    private val map: Map<WatcherExpression, WatcherPose> = mapOf(
        WatcherExpression.CALM to WatcherPose(
            eyeScaleX = 1.0f,
            eyeScaleY = 1.0f,
            upperLid = 0.0f,
            lowerLid = 0.04f,
            browY = -0.06f,
            browCurve = 0.35f,
            mouthCurve = 0.62f,
            blush = 0.14f,
            gazeX = 0.0f,
            gazeY = 0.16f,
            statusTier = 0
        ),
        WatcherExpression.WATCHING to WatcherPose(
            eyeScaleX = 1.05f,
            eyeScaleY = 0.96f,
            upperLid = 0.14f,
            lowerLid = 0.12f,
            pupilScale = 1.08f,
            browY = 0.10f,
            browTilt = 0.14f,
            browCurve = 0.08f,
            mouthWidth = 0.72f,
            mouthCurve = 0.14f,
            gazeX = 0.0f,
            gazeY = 0.42f,
            statusTier = 0
        ),
        WatcherExpression.AMUSED to WatcherPose(
            eyeScaleX = 1.04f,
            eyeScaleY = 0.96f,
            upperLid = 0.0f,
            lowerLid = 0.26f,
            pupilScale = 1.10f,
            pupilType = PupilType.SPARKLE,
            browY = -0.36f,
            browCurve = 0.55f,
            mouthWidth = 1.10f,
            mouthCurve = 0.92f,
            mouthOpen = 0.54f,
            mouthType = MouthType.LAUGH,
            blush = 0.55f,
            sparkles = 0.50f,
            gazeX = 0.0f,
            gazeY = 0.04f,
            statusTier = 0
        ),
        WatcherExpression.SURPRISED to WatcherPose(
            eyeScaleX = 1.16f,
            eyeScaleY = 1.22f,
            upperLid = 0.0f,
            lowerLid = 0.0f,
            pupilScale = 0.76f,
            browY = -0.82f,
            browCurve = 0.75f,
            mouthWidth = 0.42f,
            mouthCurve = 0.0f,
            mouthOpen = 0.88f,
            mouthType = MouthType.O,
            gazeX = 0.0f,
            gazeY = -0.10f,
            statusTier = 0
        ),
        WatcherExpression.SUSPICIOUS to WatcherPose(
            eyeScaleX = 1.02f,
            eyeScaleY = 0.84f,
            leftSquint = 0.22f,
            rightSquint = 0.04f,
            upperLid = 0.42f,
            lowerLid = 0.20f,
            pupilScale = 0.92f,
            browY = -0.04f,
            browLeftOffset = -0.58f,
            browRightOffset = 0.28f,
            browTilt = 0.15f,
            browCurve = 0.25f,
            mouthWidth = 0.85f,
            mouthCurve = -0.10f,
            mouthShiftX = 0.28f,
            gazeX = 0.68f,
            gazeY = 0.08f,
            statusTier = 1
        ),
        WatcherExpression.TIRED to WatcherPose(
            eyeScaleX = 0.98f,
            eyeScaleY = 0.88f,
            upperLid = 0.46f,
            lowerLid = 0.14f,
            upperLidAngle = -0.14f,
            eyeBags = 0.90f,
            pupilScale = 0.90f,
            browY = 0.18f,
            browTilt = -0.35f,
            browCurve = 0.05f,
            mouthWidth = 0.78f,
            mouthCurve = -0.32f,
            mouthWobble = 0.35f,
            mouthType = MouthType.WAVY,
            headDroop = 0.42f,
            energy = 0.35f,
            gazeX = -0.06f,
            gazeY = 0.28f,
            statusTier = 1
        ),
        WatcherExpression.DROWSY to WatcherPose(
            eyeScaleX = 0.96f,
            eyeScaleY = 0.86f,
            upperLid = 0.58f,
            lowerLid = 0.18f,
            upperLidAngle = -0.10f,
            eyeBags = 0.55f,
            pupilScale = 0.86f,
            browY = 0.22f,
            browTilt = -0.24f,
            browCurve = 0.18f,
            mouthWidth = 0.50f,
            mouthCurve = -0.10f,
            mouthOpen = 0.54f,
            mouthType = MouthType.YAWN,
            headDroop = 0.56f,
            sleepNod = 1.0f,
            energy = 0.25f,
            gazeX = 0.05f,
            gazeY = 0.25f,
            statusTier = 1
        ),
        WatcherExpression.SLEEPING to WatcherPose(
            eyeMode = EyeMode.CLOSED_SLEEP,
            upperLid = 1.0f,
            browY = 0.34f,
            browTilt = -0.12f,
            browCurve = 0.35f,
            mouthWidth = 0.36f,
            mouthCurve = 0.0f,
            mouthOpen = 0.28f,
            mouthType = MouthType.O,
            blush = 0.28f,
            zzz = 1.0f,
            headDroop = 0.55f,
            energy = 0.20f,
            gazeX = 0.0f,
            gazeY = 0.0f,
            statusTier = 0
        ),
        WatcherExpression.WORRIED to WatcherPose(
            eyeScaleX = 1.04f,
            eyeScaleY = 1.04f,
            upperLid = 0.18f,
            lowerLid = 0.10f,
            upperLidAngle = -0.24f,
            pupilScale = 0.90f,
            browY = -0.18f,
            browTilt = -0.82f,
            browCurve = 0.45f,
            mouthWidth = 0.88f,
            mouthCurve = -0.52f,
            mouthWobble = 0.70f,
            mouthType = MouthType.WAVY,
            sweatDrop = 0.90f,
            gazeX = -0.22f,
            gazeY = 0.22f,
            statusTier = 1
        ),
        WatcherExpression.FRUSTRATED to WatcherPose(
            eyeMode = EyeMode.SQUEEZE,
            upperLid = 0.90f,
            browY = 0.30f,
            browTilt = 0.88f,
            browCurve = -0.35f,
            mouthWidth = 1.05f,
            mouthCurve = -0.30f,
            mouthWobble = 0.90f,
            mouthType = MouthType.TEETH,
            steamPuff = 1.0f,
            jitter = 0.55f,
            energy = 1.40f,
            gazeX = 0.0f,
            gazeY = 0.0f,
            statusTier = 2
        ),
        WatcherExpression.ANGRY to WatcherPose(
            eyeScaleX = 1.06f,
            eyeScaleY = 0.92f,
            upperLid = 0.34f,
            lowerLid = 0.22f,
            upperLidAngle = 0.44f,
            pupilScale = 0.76f,
            browY = 0.36f,
            browTilt = 1.0f,
            browCurve = -0.30f,
            mouthWidth = 1.10f,
            mouthCurve = -0.88f,
            mouthOpen = 0.58f,
            mouthType = MouthType.TEETH,
            angerVein = 1.0f,
            steamPuff = 0.55f,
            jitter = 0.85f,
            energy = 1.65f,
            gazeX = 0.0f,
            gazeY = 0.05f,
            statusTier = 2
        ),
        WatcherExpression.DIZZY to WatcherPose(
            eyeScaleX = 1.10f,
            eyeScaleY = 1.08f,
            upperLid = 0.06f,
            lowerLid = 0.14f,
            pupilScale = 1.24f,
            pupilType = PupilType.SPIRAL,
            browY = -0.28f,
            browTilt = -0.35f,
            browLeftOffset = -0.22f,
            browRightOffset = 0.22f,
            mouthWidth = 0.92f,
            mouthCurve = -0.15f,
            mouthWobble = 1.0f,
            mouthType = MouthType.WAVY,
            sweatDrop = 0.50f,
            gazeX = 0.0f,
            gazeY = 0.0f,
            statusTier = 1
        ),
        WatcherExpression.LOVE to WatcherPose(
            eyeScaleX = 1.08f,
            eyeScaleY = 1.05f,
            upperLid = 0.0f,
            lowerLid = 0.34f,
            pupilScale = 1.24f,
            pupilType = PupilType.HEART,
            browY = -0.42f,
            browCurve = 0.65f,
            mouthWidth = 1.12f,
            mouthCurve = 0.95f,
            mouthOpen = 0.28f,
            blush = 0.85f,
            sparkles = 1.0f,
            gazeX = 0.0f,
            gazeY = 0.05f,
            statusTier = 0
        )
    )

    fun poseFor(expression: WatcherExpression): WatcherPose =
        map[expression] ?: map.getValue(WatcherExpression.CALM)
}

class SpringFloat(
    var value: Float = 0f,
    var stiffness: Float = 290f,
    var damping: Float = 22f
) {
    var target: Float = value
    var velocity: Float = 0f

    fun step(dtSeconds: Float): Float {
        val dt = dtSeconds.coerceIn(0.001f, 0.05f)
        val force = (target - value) * stiffness
        velocity += force * dt
        velocity *= exp(-damping * dt)
        value += velocity * dt
        if (!value.isFinite()) value = target
        if (!velocity.isFinite()) velocity = 0f
        return value
    }

    fun impulse(dv: Float) {
        velocity += dv
    }

    fun snap(newValue: Float) {
        value = newValue
        target = newValue
        velocity = 0f
    }
}

object WatcherPoseInterpolator {

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    fun blendPose(into: WatcherPose, target: WatcherPose, alpha: Float) {
        val t = alpha.coerceIn(0f, 1f)
        into.eyeScaleX = lerp(into.eyeScaleX, target.eyeScaleX, t)
        into.eyeScaleY = lerp(into.eyeScaleY, target.eyeScaleY, t)
        into.leftSquint = lerp(into.leftSquint, target.leftSquint, t)
        into.rightSquint = lerp(into.rightSquint, target.rightSquint, t)
        into.upperLid = lerp(into.upperLid, target.upperLid, t).coerceIn(0f, 1f)
        into.lowerLid = lerp(into.lowerLid, target.lowerLid, t).coerceIn(0f, 1f)
        into.upperLidAngle = lerp(into.upperLidAngle, target.upperLidAngle, t)
        into.eyeMode = target.eyeMode
        into.eyeBags = lerp(into.eyeBags, target.eyeBags, t).coerceIn(0f, 1f)
        into.pupilScale = lerp(into.pupilScale, target.pupilScale, t)
        into.pupilType = target.pupilType
        into.browY = lerp(into.browY, target.browY, t)
        into.browTilt = lerp(into.browTilt, target.browTilt, t)
        into.browCurve = lerp(into.browCurve, target.browCurve, t)
        into.browLeftOffset = lerp(into.browLeftOffset, target.browLeftOffset, t)
        into.browRightOffset = lerp(into.browRightOffset, target.browRightOffset, t)
        into.mouthWidth = lerp(into.mouthWidth, target.mouthWidth, t)
        into.mouthCurve = lerp(into.mouthCurve, target.mouthCurve, t)
        into.mouthOpen = lerp(into.mouthOpen, target.mouthOpen, t).coerceIn(0f, 1f)
        into.mouthWobble = lerp(into.mouthWobble, target.mouthWobble, t).coerceIn(0f, 1f)
        into.mouthShiftX = lerp(into.mouthShiftX, target.mouthShiftX, t)
        into.mouthType = target.mouthType
        into.blush = lerp(into.blush, target.blush, t).coerceIn(0f, 1f)
        into.sweatDrop = lerp(into.sweatDrop, target.sweatDrop, t).coerceIn(0f, 1f)
        into.angerVein = lerp(into.angerVein, target.angerVein, t).coerceIn(0f, 1f)
        into.steamPuff = lerp(into.steamPuff, target.steamPuff, t).coerceIn(0f, 1f)
        into.sparkles = lerp(into.sparkles, target.sparkles, t).coerceIn(0f, 1f)
        into.zzz = lerp(into.zzz, target.zzz, t).coerceIn(0f, 1f)
        into.headDroop = lerp(into.headDroop, target.headDroop, t).coerceIn(0f, 1f)
        into.sleepNod = lerp(into.sleepNod, target.sleepNod, t).coerceIn(0f, 1f)
        into.jitter = lerp(into.jitter, target.jitter, t).coerceIn(0f, 1f)
        into.energy = lerp(into.energy, target.energy, t)
        into.gazeX = lerp(into.gazeX, target.gazeX, t).coerceIn(-1f, 1f)
        into.gazeY = lerp(into.gazeY, target.gazeY, t).coerceIn(-1f, 1f)
        into.statusTier = target.statusTier
    }

    data class ScrollWatchSample(
        val gazeY: Float,
        val liftOffset: Float,
        val browLift: Float
    )

    /**
     * Exact scroll-watch curve ported from `rig-engine.js`:
     * watches down -> sweeps gaze up with the scrolling reel -> settles back down.
     */
    fun sampleScrollWatch(progress: Float, targetGazeY: Float, dir: Float = 1f): ScrollWatchSample {
        val t = progress.coerceIn(0f, 1f)
        return when {
            t < 0.42f -> {
                val p = t / 0.42f
                val ease = 1f - (1f - p) * (1f - p)
                ScrollWatchSample(
                    gazeY = lerp(0.32f * dir, -0.82f * dir, ease).coerceIn(-1f, 1f),
                    liftOffset = sin(p * PI).toFloat() * 0.95f,
                    browLift = -0.35f * sin(p * PI).toFloat()
                )
            }
            t < 0.68f -> {
                val p = (t - 0.42f) / 0.26f
                ScrollWatchSample(
                    gazeY = lerp(-0.82f * dir, -0.58f * dir, p).coerceIn(-1f, 1f),
                    liftOffset = 0.32f * (1f - p),
                    browLift = -0.15f * (1f - p)
                )
            }
            else -> {
                val p = (t - 0.68f) / 0.32f
                val ease = 1f - (1f - p).toDouble().pow(2.0).toFloat()
                ScrollWatchSample(
                    gazeY = lerp(-0.58f * dir, targetGazeY, ease).coerceIn(-1f, 1f),
                    liftOffset = 0f,
                    browLift = 0f
                )
            }
        }
    }

    fun sampleBlinkOpenness(progress: Float): Float {
        val bt = progress.coerceIn(0f, 1f)
        return if (bt < 0.42f) {
            (1f - 0.94f * (bt / 0.42f)).coerceIn(0.06f, 1f)
        } else {
            (0.06f + 0.94f * ((bt - 0.42f) / 0.58f)).coerceIn(0.06f, 1f)
        }
    }
}
