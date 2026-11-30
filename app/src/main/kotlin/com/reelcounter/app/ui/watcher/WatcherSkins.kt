package com.reelcounter.app.ui.watcher

import com.reelcounter.app.domain.model.WatcherAvatarConfig
import com.reelcounter.app.domain.model.WatcherSkinId

data class FaceBox(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val eyeScale: Float = 1f,
    val eyeSpread: Float = 1f,
    val mouthOffsetY: Float = 0f
)

data class EyeStyle(
    val useSclera: Boolean = true,
    val ledGlow: Boolean = false,
    val scleraOutline: Boolean = false
)

data class SkinPalette(
    val shellPrimary: Int,
    val shellSecondary: Int,
    val shellHighlight: Int,
    val shellRim: Int,
    val shellGlow: Int,
    val sclera: Int,
    val iris: Int,
    val pupil: Int,
    val ink: Int,
    val brow: Int,
    val blush: Int,
    val accent: Int
)

data class WatcherSkinSpec(
    val id: WatcherSkinId,
    val faceBox: FaceBox,
    val eyeStyle: EyeStyle,
    val palettes: Map<Int, SkinPalette>
)

object WatcherSkins {

    private fun argb(hex: Long): Int = (0xFF000000L or (hex and 0x00FFFFFFL)).toInt()

    private val classicOrbPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFACC15),
            shellSecondary = argb(0xEAB308),
            shellHighlight = argb(0xFEF08A),
            shellRim = argb(0xCA8A04),
            shellGlow = argb(0xFACC15),
            sclera = argb(0xFFFFFF),
            iris = argb(0x292524),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x1F242D),
            blush = argb(0xFB7185),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFBBF24),
            shellSecondary = argb(0xD97706),
            shellHighlight = argb(0xFDE68A),
            shellRim = argb(0xB45309),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0x292524),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x1F242D),
            blush = argb(0xFB7185),
            accent = argb(0x38BDF8)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xF87171),
            shellSecondary = argb(0xDC2626),
            shellHighlight = argb(0xFCA5A5),
            shellRim = argb(0x991B1B),
            shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF),
            iris = argb(0x292524),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x18181B),
            blush = argb(0xFDA4AF),
            accent = argb(0xEF4444)
        )
    )

    private val matteMinimalPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x232834),
            shellSecondary = argb(0x161922),
            shellHighlight = argb(0x343B4C),
            shellRim = argb(0x10B981),
            shellGlow = argb(0x34D399),
            sclera = argb(0xFFFFFF),
            iris = argb(0x10B981),
            pupil = argb(0x0A0B0E),
            ink = argb(0xF8FAFC),
            brow = argb(0xE2E8F0),
            blush = argb(0x10B981),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0x262420),
            shellSecondary = argb(0x171512),
            shellHighlight = argb(0x38342C),
            shellRim = argb(0xF59E0B),
            shellGlow = argb(0xFBBF24),
            sclera = argb(0xFEF3C7),
            iris = argb(0xD97706),
            pupil = argb(0x0A0B0E),
            ink = argb(0xFDE68A),
            brow = argb(0xFBBF24),
            blush = argb(0xF59E0B),
            accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0x2D1A1F),
            shellSecondary = argb(0x1B0F13),
            shellHighlight = argb(0x42242B),
            shellRim = argb(0xEF4444),
            shellGlow = argb(0xF87171),
            sclera = argb(0xFEE2E2),
            iris = argb(0xDC2626),
            pupil = argb(0x0A0B0E),
            ink = argb(0xFCA5A5),
            brow = argb(0xF87171),
            blush = argb(0xEF4444),
            accent = argb(0xEF4444)
        )
    )

    private val squishyBlobPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x34D399),
            shellSecondary = argb(0x059669),
            shellHighlight = argb(0xA7F3D0),
            shellRim = argb(0x047857),
            shellGlow = argb(0x34D399),
            sclera = argb(0xFFFFFF),
            iris = argb(0x064E3B),
            pupil = argb(0x0B1215),
            ink = argb(0x062C22),
            brow = argb(0x064E3B),
            blush = argb(0xFB7185),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFBBF24),
            shellSecondary = argb(0xD97706),
            shellHighlight = argb(0xFDE68A),
            shellRim = argb(0xB45309),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0x451A03),
            pupil = argb(0x111318),
            ink = argb(0x451A03),
            brow = argb(0x451A03),
            blush = argb(0xFB7185),
            accent = argb(0x38BDF8)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFB7185),
            shellSecondary = argb(0xE11D48),
            shellHighlight = argb(0xFECDD3),
            shellRim = argb(0x9F1239),
            shellGlow = argb(0xFB7185),
            sclera = argb(0xFFFFFF),
            iris = argb(0x4C0519),
            pupil = argb(0x111318),
            ink = argb(0x4C0519),
            brow = argb(0x4C0519),
            blush = argb(0xFFE4E6),
            accent = argb(0xFB7185)
        )
    )

    private val cyberBotPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x384152),
            shellSecondary = argb(0x222938),
            shellHighlight = argb(0x526077),
            shellRim = argb(0x38BDF8),
            shellGlow = argb(0x38BDF8),
            sclera = argb(0x7DD3FC),
            iris = argb(0xE0F2FE),
            pupil = argb(0x0284C7),
            ink = argb(0x7DD3FC),
            brow = argb(0xBAE6FD),
            blush = argb(0xF472B6),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0x3B352A),
            shellSecondary = argb(0x231F18),
            shellHighlight = argb(0x574E3E),
            shellRim = argb(0xFBBF24),
            shellGlow = argb(0xFBBF24),
            sclera = argb(0xFCD34D),
            iris = argb(0xFEF3C7),
            pupil = argb(0xD97706),
            ink = argb(0xFCD34D),
            brow = argb(0xFDE68A),
            blush = argb(0xFB923C),
            accent = argb(0xFBBF24)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0x3F262D),
            shellSecondary = argb(0x241318),
            shellHighlight = argb(0x5D3842),
            shellRim = argb(0xFB7185),
            shellGlow = argb(0xEF4444),
            sclera = argb(0xFDA4AF),
            iris = argb(0xFFE4E6),
            pupil = argb(0xE11D48),
            ink = argb(0xFDA4AF),
            brow = argb(0xFECDD3),
            blush = argb(0xF43F5E),
            accent = argb(0xEF4444)
        )
    )

    private val nekoCatPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFDBA74),
            shellSecondary = argb(0xEA580C),
            shellHighlight = argb(0xFED7AA),
            shellRim = argb(0xC2410C),
            shellGlow = argb(0xFB923C),
            sclera = argb(0xFFFFFF),
            iris = argb(0x15803D),
            pupil = argb(0x111318),
            ink = argb(0x29180B),
            brow = argb(0x431407),
            blush = argb(0xFB7185),
            accent = argb(0xF472B6)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFCD34D),
            shellSecondary = argb(0xD97706),
            shellHighlight = argb(0xFEF08A),
            shellRim = argb(0xB45309),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0xB45309),
            pupil = argb(0x111318),
            ink = argb(0x29180B),
            brow = argb(0x431407),
            blush = argb(0xFB7185),
            accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFCA5A5),
            shellSecondary = argb(0xDC2626),
            shellHighlight = argb(0xFECACA),
            shellRim = argb(0x991B1B),
            shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF),
            iris = argb(0x991B1B),
            pupil = argb(0x111318),
            ink = argb(0x2D0A0A),
            brow = argb(0x450A0A),
            blush = argb(0xFDA4AF),
            accent = argb(0xEF4444)
        )
    )

    private val ghostBooPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xF1F5F9),
            shellSecondary = argb(0xCBD5E1),
            shellHighlight = argb(0xFFFFFF),
            shellRim = argb(0x94A3B8),
            shellGlow = argb(0xE2E8F0),
            sclera = argb(0xFFFFFF),
            iris = argb(0x6366F1),
            pupil = argb(0x0F172A),
            ink = argb(0x0F172A),
            brow = argb(0x334155),
            blush = argb(0xFDA4AF),
            accent = argb(0x818CF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFEF3C7),
            shellSecondary = argb(0xFCD34D),
            shellHighlight = argb(0xFFFBEB),
            shellRim = argb(0xF59E0B),
            shellGlow = argb(0xFBBF24),
            sclera = argb(0xFFFFFF),
            iris = argb(0xD97706),
            pupil = argb(0x1E1B4B),
            ink = argb(0x271705),
            brow = argb(0x451A03),
            blush = argb(0xFB7185),
            accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFFE4E6),
            shellSecondary = argb(0xFDA4AF),
            shellHighlight = argb(0xFFF1F2),
            shellRim = argb(0xE11D48),
            shellGlow = argb(0xFB7185),
            sclera = argb(0xFFFFFF),
            iris = argb(0xE11D48),
            pupil = argb(0x18090C),
            ink = argb(0x4C0519),
            brow = argb(0x881337),
            blush = argb(0xFB7185),
            accent = argb(0xEF4444)
        )
    )

    private val frostedGlassPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x38BDF8),
            shellSecondary = argb(0x6366F1),
            shellHighlight = argb(0xE0F2FE),
            shellRim = argb(0xBAE6FD),
            shellGlow = argb(0x38BDF8),
            sclera = argb(0xFFFFFF),
            iris = argb(0x0284C7),
            pupil = argb(0x090D16),
            ink = argb(0xF8FAFC),
            brow = argb(0xE0F2FE),
            blush = argb(0xF472B6),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFBBF24),
            shellSecondary = argb(0xF97316),
            shellHighlight = argb(0xFEF3C7),
            shellRim = argb(0xFDE68A),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0xD97706),
            pupil = argb(0x0F172A),
            ink = argb(0xFFFBEB),
            brow = argb(0xFEF3C7),
            blush = argb(0xFB7185),
            accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFB7185),
            shellSecondary = argb(0xDC2626),
            shellHighlight = argb(0xFFE4E6),
            shellRim = argb(0xFECDD3),
            shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF),
            iris = argb(0xBE123C),
            pupil = argb(0x090D16),
            ink = argb(0xFFF1F2),
            brow = argb(0xFFE4E6),
            blush = argb(0xFDA4AF),
            accent = argb(0xEF4444)
        )
    )

    private val bigEyesPalettes = mapOf(
        0 to classicOrbPalettes.getValue(0).copy(iris = argb(0x1E293B), pupil = argb(0x0F172A)),
        1 to classicOrbPalettes.getValue(1),
        2 to classicOrbPalettes.getValue(2)
    )

    private val brilliantGeoPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x00C853),
            shellSecondary = argb(0x009E42),
            shellHighlight = argb(0x69F0AE),
            shellRim = argb(0x111318),
            shellGlow = argb(0x00C853),
            sclera = argb(0xFFFFFF),
            iris = argb(0x1E293B),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFB7185),
            accent = argb(0x2563EB)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFFB300),
            shellSecondary = argb(0xE09100),
            shellHighlight = argb(0xFFE082),
            shellRim = argb(0x111318),
            shellGlow = argb(0xFFB300),
            sclera = argb(0xFFFFFF),
            iris = argb(0x1E293B),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFB7185),
            accent = argb(0x2563EB)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFF4D4D),
            shellSecondary = argb(0xD92B2B),
            shellHighlight = argb(0xFF9E9E),
            shellRim = argb(0x111318),
            shellGlow = argb(0xFF4D4D),
            sclera = argb(0xFFFFFF),
            iris = argb(0x1E293B),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFDA4AF),
            accent = argb(0x2563EB)
        )
    )

    private val brilliantSparkPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x3B82F6),
            shellSecondary = argb(0x1D4ED8),
            shellHighlight = argb(0x93C5FD),
            shellRim = argb(0x111318),
            shellGlow = argb(0x3B82F6),
            sclera = argb(0xFFFFFF),
            iris = argb(0x1E293B),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xF472B6),
            accent = argb(0xFACC15)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xF59E0B),
            shellSecondary = argb(0xD97706),
            shellHighlight = argb(0xFDE68A),
            shellRim = argb(0x111318),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0x1E293B),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFB7185),
            accent = argb(0x3B82F6)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xF43F5E),
            shellSecondary = argb(0xBE123C),
            shellHighlight = argb(0xFDA4AF),
            shellRim = argb(0x111318),
            shellGlow = argb(0xF43F5E),
            sclera = argb(0xFFFFFF),
            iris = argb(0x1E293B),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFECDD3),
            accent = argb(0xFACC15)
        )
    )

    private val boyAvatarPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xF6C8A0),
            shellSecondary = argb(0xDC9F6E),
            shellHighlight = argb(0xFFE4C8),
            shellRim = argb(0x111318),
            shellGlow = argb(0x10B981),
            sclera = argb(0xFFFFFF),
            iris = argb(0x4B3222),
            pupil = argb(0x111318),
            ink = argb(0x1A1512),
            brow = argb(0x1D2028),
            blush = argb(0xFB7185),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xF6C8A0),
            shellSecondary = argb(0xDC9F6E),
            shellHighlight = argb(0xFFE4C8),
            shellRim = argb(0x111318),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0x4B3222),
            pupil = argb(0x111318),
            ink = argb(0x1A1512),
            brow = argb(0x1D2028),
            blush = argb(0xFB7185),
            accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xF6C8A0),
            shellSecondary = argb(0xDC9F6E),
            shellHighlight = argb(0xFFE4C8),
            shellRim = argb(0x111318),
            shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF),
            iris = argb(0x4B3222),
            pupil = argb(0x111318),
            ink = argb(0x1A1512),
            brow = argb(0x1D2028),
            blush = argb(0xF43F5E),
            accent = argb(0xEF4444)
        )
    )

    private val girlAvatarPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFFE0C8),
            shellSecondary = argb(0xF0BC99),
            shellHighlight = argb(0xFFF0E3),
            shellRim = argb(0x111318),
            shellGlow = argb(0x10B981),
            sclera = argb(0xFFFFFF),
            iris = argb(0x5E3724),
            pupil = argb(0x111318),
            ink = argb(0x1A1512),
            brow = argb(0x3D2418),
            blush = argb(0xFB7185),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFFE0C8),
            shellSecondary = argb(0xF0BC99),
            shellHighlight = argb(0xFFF0E3),
            shellRim = argb(0x111318),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0x5E3724),
            pupil = argb(0x111318),
            ink = argb(0x1A1512),
            brow = argb(0x3D2418),
            blush = argb(0xFB7185),
            accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFFE0C8),
            shellSecondary = argb(0xF0BC99),
            shellHighlight = argb(0xFFF0E3),
            shellRim = argb(0x111318),
            shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF),
            iris = argb(0x5E3724),
            pupil = argb(0x111318),
            ink = argb(0x1A1512),
            brow = argb(0x3D2418),
            blush = argb(0xF43F5E),
            accent = argb(0xEF4444)
        )
    )

    private val legacyFlatPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFACC15),
            shellSecondary = argb(0xFACC15),
            shellHighlight = argb(0xFACC15),
            shellRim = argb(0xEAB308),
            shellGlow = argb(0xFACC15),
            sclera = argb(0xFFFFFF),
            iris = argb(0x111318),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFB7185),
            accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFBBF24),
            shellSecondary = argb(0xFBBF24),
            shellHighlight = argb(0xFBBF24),
            shellRim = argb(0xD97706),
            shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF),
            iris = argb(0x111318),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFB7185),
            accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xF87171),
            shellSecondary = argb(0xF87171),
            shellHighlight = argb(0xF87171),
            shellRim = argb(0xDC2626),
            shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF),
            iris = argb(0x111318),
            pupil = argb(0x111318),
            ink = argb(0x111318),
            brow = argb(0x111318),
            blush = argb(0xFDA4AF),
            accent = argb(0xEF4444)
        )
    )

    private val socialInstagramPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xE1306C), shellSecondary = argb(0x833AB4), shellHighlight = argb(0xFCAF45),
            shellRim = argb(0xFFFFFF), shellGlow = argb(0xE1306C),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFDE047), accent = argb(0xFCAF45)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xE1306C), shellSecondary = argb(0x833AB4), shellHighlight = argb(0xFCAF45),
            shellRim = argb(0xF59E0B), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0xFFFBEB), brow = argb(0xFEF3C7), blush = argb(0xFDE047), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xDC2626), shellSecondary = argb(0x991B1B), shellHighlight = argb(0xF97316),
            shellRim = argb(0xFCA5A5), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFDA4AF), accent = argb(0xEF4444)
        )
    )

    private val socialYoutubePalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFF0033), shellSecondary = argb(0xCC0029), shellHighlight = argb(0xFF4D6D),
            shellRim = argb(0xFFFFFF), shellGlow = argb(0xFF0033),
            sclera = argb(0xFFFFFF), iris = argb(0x18181B), pupil = argb(0x09090B),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFDA4AF), accent = argb(0xFFFFFF)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xEA580C), shellSecondary = argb(0xC2410C), shellHighlight = argb(0xFB923C),
            shellRim = argb(0xFBBF24), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x18181B), pupil = argb(0x09090B),
            ink = argb(0xFFFBEB), brow = argb(0xFEF3C7), blush = argb(0xFDE047), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xB91C1C), shellSecondary = argb(0x7F1D1D), shellHighlight = argb(0xEF4444),
            shellRim = argb(0xFCA5A5), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFCA5A5), accent = argb(0xEF4444)
        )
    )

    private val socialTiktokPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x1B1F2A), shellSecondary = argb(0x0E1118), shellHighlight = argb(0x25F4EE),
            shellRim = argb(0xCBD5E1), shellGlow = argb(0x25F4EE),
            sclera = argb(0xFFFFFF), iris = argb(0x0E7490), pupil = argb(0x090D16),
            ink = argb(0xFFFFFF), brow = argb(0x25F4EE), blush = argb(0xFE2C55), accent = argb(0x25F4EE)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0x221E16), shellSecondary = argb(0x120F0A), shellHighlight = argb(0xFBBF24),
            shellRim = argb(0xFDE68A), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFEF3C7), iris = argb(0x92400E), pupil = argb(0x18140E),
            ink = argb(0xFDE68A), brow = argb(0xFBBF24), blush = argb(0xFB923C), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0x261218), shellSecondary = argb(0x12080B), shellHighlight = argb(0xFB7185),
            shellRim = argb(0xFECDD3), shellGlow = argb(0xFE2C55),
            sclera = argb(0xFFE4E6), iris = argb(0xBE123C), pupil = argb(0x1C0D12),
            ink = argb(0xFECDD3), brow = argb(0xFE2C55), blush = argb(0xEF4444), accent = argb(0xFE2C55)
        )
    )

    private val socialFacebookPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x1877F2), shellSecondary = argb(0x0F56B3), shellHighlight = argb(0x60A5FA),
            shellRim = argb(0x93C5FD), shellGlow = argb(0x1877F2),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x0F172A),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFDA4AF), accent = argb(0xFFFFFF)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0x2563EB), shellSecondary = argb(0x1D4ED8), shellHighlight = argb(0x93C5FD),
            shellRim = argb(0xF59E0B), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x0F172A),
            ink = argb(0xFEF3C7), brow = argb(0xFDE68A), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xDC2626), shellSecondary = argb(0x991B1B), shellHighlight = argb(0xF87171),
            shellRim = argb(0xFCA5A5), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFCA5A5), accent = argb(0xEF4444)
        )
    )

    private val socialSnapchatPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFFFC00), shellSecondary = argb(0xEAB308), shellHighlight = argb(0xFEF9C3),
            shellRim = argb(0x111318), shellGlow = argb(0xFFFC00),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFBBF24), shellSecondary = argb(0xD97706), shellHighlight = argb(0xFEF08A),
            shellRim = argb(0x111318), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xF87171), shellSecondary = argb(0xDC2626), shellHighlight = argb(0xFCA5A5),
            shellRim = argb(0x111318), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFDA4AF), accent = argb(0xEF4444)
        )
    )

    private val socialXPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x262B38), shellSecondary = argb(0x161922), shellHighlight = argb(0x525C75),
            shellRim = argb(0xE2E8F0), shellGlow = argb(0x38BDF8),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x090D14),
            ink = argb(0xF8FAFC), brow = argb(0x38BDF8), blush = argb(0xF472B6), accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0x2E281E), shellSecondary = argb(0x1A150E), shellHighlight = argb(0x5A4D38),
            shellRim = argb(0xFDE68A), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFEF3C7), iris = argb(0x78350F), pupil = argb(0x090D14),
            ink = argb(0xFDE68A), brow = argb(0xFBBF24), blush = argb(0xFB923C), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0x361E24), shellSecondary = argb(0x1D0F13), shellHighlight = argb(0x66333D),
            shellRim = argb(0xFECDD3), shellGlow = argb(0xEF4444),
            sclera = argb(0xFEE2E2), iris = argb(0x7F1D1D), pupil = argb(0x090D14),
            ink = argb(0xFECDD3), brow = argb(0xFB7185), blush = argb(0xF43F5E), accent = argb(0xEF4444)
        )
    )

    private val socialRedditPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFF4500), shellSecondary = argb(0xCC3700), shellHighlight = argb(0xFF7744),
            shellRim = argb(0x111318), shellGlow = argb(0xFF4500),
            sclera = argb(0xFFFFFF), iris = argb(0xFF4500), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0xFF4500)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xF59E0B), shellSecondary = argb(0xD97706), shellHighlight = argb(0xFBBF24),
            shellRim = argb(0x111318), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0xD97706), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xDC2626), shellSecondary = argb(0x991B1B), shellHighlight = argb(0xF87171),
            shellRim = argb(0x111318), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0xDC2626), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFCA5A5), accent = argb(0xEF4444)
        )
    )

    private val socialThreadsPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x20232C), shellSecondary = argb(0x14161D), shellHighlight = argb(0x323746),
            shellRim = argb(0xE2E8F0), shellGlow = argb(0xE2E8F0),
            sclera = argb(0xFFFFFF), iris = argb(0x18181B), pupil = argb(0x09090B),
            ink = argb(0xFAFAFA), brow = argb(0xFAFAFA), blush = argb(0xF472B6), accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0x262118), shellSecondary = argb(0x17140E), shellHighlight = argb(0x3D3526),
            shellRim = argb(0xFBBF24), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFEF3C7), iris = argb(0x92400E), pupil = argb(0x09090B),
            ink = argb(0xFDE68A), brow = argb(0xFBBF24), blush = argb(0xFB923C), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0x2E181D), shellSecondary = argb(0x1C0D10), shellHighlight = argb(0x47232A),
            shellRim = argb(0xFB7185), shellGlow = argb(0xEF4444),
            sclera = argb(0xFEE2E2), iris = argb(0x991B1B), pupil = argb(0x09090B),
            ink = argb(0xFCA5A5), brow = argb(0xF87171), blush = argb(0xFB7185), accent = argb(0xEF4444)
        )
    )

    private val socialLinkedinPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0x0A66C2), shellSecondary = argb(0x004182), shellHighlight = argb(0x378FE9),
            shellRim = argb(0x70B5F9), shellGlow = argb(0x0A66C2),
            sclera = argb(0xFFFFFF), iris = argb(0x0F172A), pupil = argb(0x090D16),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFDA4AF), accent = argb(0xFFFFFF)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0x0284C7), shellSecondary = argb(0x0369A1), shellHighlight = argb(0x38BDF8),
            shellRim = argb(0xF59E0B), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x0F172A), pupil = argb(0x090D16),
            ink = argb(0xFEF3C7), brow = argb(0xFDE68A), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xDC2626), shellSecondary = argb(0x991B1B), shellHighlight = argb(0xF87171),
            shellRim = argb(0xFCA5A5), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFCA5A5), accent = argb(0xEF4444)
        )
    )

    private val socialPinterestPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xE60023), shellSecondary = argb(0xAD081B), shellHighlight = argb(0xFF4D6A),
            shellRim = argb(0xFFFFFF), shellGlow = argb(0xE60023),
            sclera = argb(0xFFFFFF), iris = argb(0x18181B), pupil = argb(0x09090B),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFDA4AF), accent = argb(0xFFFFFF)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xEA580C), shellSecondary = argb(0xC2410C), shellHighlight = argb(0xFB923C),
            shellRim = argb(0xFBBF24), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x18181B), pupil = argb(0x09090B),
            ink = argb(0xFEF3C7), brow = argb(0xFDE68A), blush = argb(0xFDE047), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0x991B1B), shellSecondary = argb(0x7F1D1D), shellHighlight = argb(0xEF4444),
            shellRim = argb(0xFCA5A5), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x111318), pupil = argb(0x111318),
            ink = argb(0xFFFFFF), brow = argb(0xFFFFFF), blush = argb(0xFCA5A5), accent = argb(0xEF4444)
        )
    )

    private val sportFootballPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xF8FAFC), shellSecondary = argb(0xCBD5E1), shellHighlight = argb(0xFFFFFF),
            shellRim = argb(0x111318), shellGlow = argb(0x10B981),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0x10B981)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFEF3C7), shellSecondary = argb(0xFDE68A), shellHighlight = argb(0xFFFBEB),
            shellRim = argb(0xD97706), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x78350F), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFEE2E2), shellSecondary = argb(0xFCA5A5), shellHighlight = argb(0xFFF1F2),
            shellRim = argb(0xDC2626), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x7F1D1D), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xF43F5E), accent = argb(0xEF4444)
        )
    )

    private val sportBasketballPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xF97316), shellSecondary = argb(0xC2410C), shellHighlight = argb(0xFDBA74),
            shellRim = argb(0x1C1917), shellGlow = argb(0xF97316),
            sclera = argb(0xFFFFFF), iris = argb(0x1C1917), pupil = argb(0x0C0A09),
            ink = argb(0x1C1917), brow = argb(0x1C1917), blush = argb(0xFB7185), accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xF59E0B), shellSecondary = argb(0xB45309), shellHighlight = argb(0xFDE68A),
            shellRim = argb(0x1C1917), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x1C1917), pupil = argb(0x0C0A09),
            ink = argb(0x1C1917), brow = argb(0x1C1917), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xEF4444), shellSecondary = argb(0x991B1B), shellHighlight = argb(0xFCA5A5),
            shellRim = argb(0x1C1917), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x1C1917), pupil = argb(0x0C0A09),
            ink = argb(0x1C1917), brow = argb(0x1C1917), blush = argb(0xFECDD3), accent = argb(0xEF4444)
        )
    )

    private val sportCricketBatPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xEBB874), shellSecondary = argb(0xC4843D), shellHighlight = argb(0xFAD9A6),
            shellRim = argb(0x10B981), shellGlow = argb(0x10B981),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0x1E140B), brow = argb(0xB91C1C), blush = argb(0xFB7185), accent = argb(0x10B981)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xEBB874), shellSecondary = argb(0xC4843D), shellHighlight = argb(0xFAD9A6),
            shellRim = argb(0xF59E0B), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x78350F), pupil = argb(0x111318),
            ink = argb(0x1E140B), brow = argb(0x92400E), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xEBB874), shellSecondary = argb(0xC4843D), shellHighlight = argb(0xFAD9A6),
            shellRim = argb(0xEF4444), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x7F1D1D), pupil = argb(0x111318),
            ink = argb(0x1E140B), brow = argb(0xDC2626), blush = argb(0xF43F5E), accent = argb(0xEF4444)
        )
    )

    private val sportTennisPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xBEF264), shellSecondary = argb(0x84CC16), shellHighlight = argb(0xECFCCB),
            shellRim = argb(0x365314), shellGlow = argb(0xA3E635),
            sclera = argb(0xFFFFFF), iris = argb(0x1A2E05), pupil = argb(0x111318),
            ink = argb(0x1A2E05), brow = argb(0x1A2E05), blush = argb(0xFB7185), accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFACC15), shellSecondary = argb(0xCA8A04), shellHighlight = argb(0xFEF08A),
            shellRim = argb(0x713F12), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x422006), pupil = argb(0x111318),
            ink = argb(0x271705), brow = argb(0x271705), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xF87171), shellSecondary = argb(0xDC2626), shellHighlight = argb(0xFCA5A5),
            shellRim = argb(0x7F1D1D), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x450A0A), pupil = argb(0x111318),
            ink = argb(0x2D0A0A), brow = argb(0x2D0A0A), blush = argb(0xFECDD3), accent = argb(0xEF4444)
        )
    )

    private val sportBaseballPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFAF9F6), shellSecondary = argb(0xE2E8F0), shellHighlight = argb(0xFFFFFF),
            shellRim = argb(0xDC2626), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0xDC2626)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFEF3C7), shellSecondary = argb(0xFDE68A), shellHighlight = argb(0xFFFBEB),
            shellRim = argb(0xD97706), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x78350F), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xFFE4E6), shellSecondary = argb(0xFDA4AF), shellHighlight = argb(0xFFF1F2),
            shellRim = argb(0xB91C1C), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x7F1D1D), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xF43F5E), accent = argb(0xEF4444)
        )
    )

    private val sportTrophyPalettes = mapOf(
        0 to SkinPalette(
            shellPrimary = argb(0xFACC15), shellSecondary = argb(0xCA8A04), shellHighlight = argb(0xFEF08A),
            shellRim = argb(0x111318), shellGlow = argb(0xFACC15),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0x38BDF8)
        ),
        1 to SkinPalette(
            shellPrimary = argb(0xFBBF24), shellSecondary = argb(0xB45309), shellHighlight = argb(0xFDE68A),
            shellRim = argb(0x111318), shellGlow = argb(0xF59E0B),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFB7185), accent = argb(0xF59E0B)
        ),
        2 to SkinPalette(
            shellPrimary = argb(0xF87171), shellSecondary = argb(0xB91C1C), shellHighlight = argb(0xFCA5A5),
            shellRim = argb(0x111318), shellGlow = argb(0xEF4444),
            sclera = argb(0xFFFFFF), iris = argb(0x1E293B), pupil = argb(0x111318),
            ink = argb(0x111318), brow = argb(0x111318), blush = argb(0xFECDD3), accent = argb(0xEF4444)
        )
    )

    private val specs: Map<WatcherSkinId, WatcherSkinSpec> = mapOf(
        WatcherSkinId.CLASSIC_ORB to WatcherSkinSpec(
            id = WatcherSkinId.CLASSIC_ORB,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 1.0f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = classicOrbPalettes
        ),
        WatcherSkinId.MATTE_MINIMAL to WatcherSkinSpec(
            id = WatcherSkinId.MATTE_MINIMAL,
            faceBox = FaceBox(x = 0f, y = 0.01f, scale = 0.96f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = matteMinimalPalettes
        ),
        WatcherSkinId.SQUISHY_BLOB to WatcherSkinSpec(
            id = WatcherSkinId.SQUISHY_BLOB,
            faceBox = FaceBox(x = 0f, y = 0.05f, scale = 0.94f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = squishyBlobPalettes
        ),
        WatcherSkinId.CYBER_BOT to WatcherSkinSpec(
            id = WatcherSkinId.CYBER_BOT,
            faceBox = FaceBox(x = 0f, y = 0.04f, scale = 0.86f),
            eyeStyle = EyeStyle(useSclera = false, ledGlow = true),
            palettes = cyberBotPalettes
        ),
        WatcherSkinId.NEKO_CAT to WatcherSkinSpec(
            id = WatcherSkinId.NEKO_CAT,
            faceBox = FaceBox(x = 0f, y = 0.08f, scale = 0.92f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = nekoCatPalettes
        ),
        WatcherSkinId.GHOST_BOO to WatcherSkinSpec(
            id = WatcherSkinId.GHOST_BOO,
            faceBox = FaceBox(x = 0f, y = -0.04f, scale = 0.92f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = ghostBooPalettes
        ),
        WatcherSkinId.FROSTED_GLASS to WatcherSkinSpec(
            id = WatcherSkinId.FROSTED_GLASS,
            faceBox = FaceBox(x = 0f, y = 0.01f, scale = 0.98f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = frostedGlassPalettes
        ),
        WatcherSkinId.BIG_EYES to WatcherSkinSpec(
            id = WatcherSkinId.BIG_EYES,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 1.0f, eyeScale = 1.24f, eyeSpread = 1.04f, mouthOffsetY = 0.05f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = bigEyesPalettes
        ),
        WatcherSkinId.BRILLIANT_GEO to WatcherSkinSpec(
            id = WatcherSkinId.BRILLIANT_GEO,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.94f, eyeScale = 1.12f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = brilliantGeoPalettes
        ),
        WatcherSkinId.BRILLIANT_SPARK to WatcherSkinSpec(
            id = WatcherSkinId.BRILLIANT_SPARK,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.92f, eyeScale = 1.15f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = brilliantSparkPalettes
        ),
        WatcherSkinId.BOY_AVATAR to WatcherSkinSpec(
            id = WatcherSkinId.BOY_AVATAR,
            faceBox = FaceBox(x = 0f, y = 0.08f, scale = 0.82f, eyeScale = 1.05f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = boyAvatarPalettes
        ),
        WatcherSkinId.GIRL_AVATAR to WatcherSkinSpec(
            id = WatcherSkinId.GIRL_AVATAR,
            faceBox = FaceBox(x = 0f, y = 0.08f, scale = 0.82f, eyeScale = 1.08f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = girlAvatarPalettes
        ),
        WatcherSkinId.LEGACY_FLAT to WatcherSkinSpec(
            id = WatcherSkinId.LEGACY_FLAT,
            faceBox = FaceBox(x = 0f, y = 0f, scale = 1.0f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = legacyFlatPalettes
        ),
        WatcherSkinId.SOCIAL_INSTAGRAM to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_INSTAGRAM,
            faceBox = FaceBox(x = 0f, y = 0.05f, scale = 0.72f, eyeScale = 1.08f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialInstagramPalettes
        ),
        WatcherSkinId.SOCIAL_YOUTUBE to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_YOUTUBE,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.84f, eyeScale = 1.05f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialYoutubePalettes
        ),
        WatcherSkinId.SOCIAL_TIKTOK to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_TIKTOK,
            faceBox = FaceBox(x = -0.04f, y = 0.14f, scale = 0.80f, eyeScale = 1.08f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false, scleraOutline = true),
            palettes = socialTiktokPalettes
        ),
        WatcherSkinId.SOCIAL_FACEBOOK to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_FACEBOOK,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.90f, eyeScale = 1.08f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialFacebookPalettes
        ),
        WatcherSkinId.SOCIAL_SNAPCHAT to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_SNAPCHAT,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.78f, eyeScale = 1.06f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialSnapchatPalettes
        ),
        WatcherSkinId.SOCIAL_X to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_X,
            faceBox = FaceBox(x = 0f, y = 0.04f, scale = 0.78f, eyeScale = 1.10f, mouthOffsetY = -0.02f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false, scleraOutline = true),
            palettes = socialXPalettes
        ),
        WatcherSkinId.SOCIAL_REDDIT to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_REDDIT,
            faceBox = FaceBox(x = 0f, y = 0.08f, scale = 0.84f, eyeScale = 1.05f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialRedditPalettes
        ),
        WatcherSkinId.SOCIAL_THREADS to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_THREADS,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.80f, eyeScale = 1.04f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialThreadsPalettes
        ),
        WatcherSkinId.SOCIAL_LINKEDIN to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_LINKEDIN,
            faceBox = FaceBox(x = 0f, y = 0.03f, scale = 0.88f, eyeScale = 1.04f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialLinkedinPalettes
        ),
        WatcherSkinId.SOCIAL_PINTEREST to WatcherSkinSpec(
            id = WatcherSkinId.SOCIAL_PINTEREST,
            faceBox = FaceBox(x = 0f, y = 0.0f, scale = 0.90f, eyeScale = 1.06f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = socialPinterestPalettes
        ),
        WatcherSkinId.SPORT_FOOTBALL to WatcherSkinSpec(
            id = WatcherSkinId.SPORT_FOOTBALL,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.88f, eyeScale = 1.05f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = sportFootballPalettes
        ),
        WatcherSkinId.SPORT_BASKETBALL to WatcherSkinSpec(
            id = WatcherSkinId.SPORT_BASKETBALL,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.90f, eyeScale = 1.04f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = sportBasketballPalettes
        ),
        WatcherSkinId.SPORT_CRICKET_BAT to WatcherSkinSpec(
            id = WatcherSkinId.SPORT_CRICKET_BAT,
            faceBox = FaceBox(x = 0f, y = 0.18f, scale = 0.72f, eyeScale = 1.18f, eyeSpread = 1.04f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false, scleraOutline = true),
            palettes = sportCricketBatPalettes
        ),
        WatcherSkinId.SPORT_TENNIS to WatcherSkinSpec(
            id = WatcherSkinId.SPORT_TENNIS,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.88f, eyeScale = 1.05f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = sportTennisPalettes
        ),
        WatcherSkinId.SPORT_BASEBALL to WatcherSkinSpec(
            id = WatcherSkinId.SPORT_BASEBALL,
            faceBox = FaceBox(x = 0f, y = 0.02f, scale = 0.86f, eyeScale = 1.05f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = sportBaseballPalettes
        ),
        WatcherSkinId.SPORT_TROPHY to WatcherSkinSpec(
            id = WatcherSkinId.SPORT_TROPHY,
            faceBox = FaceBox(x = 0f, y = -0.10f, scale = 0.72f, eyeScale = 1.06f),
            eyeStyle = EyeStyle(useSclera = true, ledGlow = false),
            palettes = sportTrophyPalettes
        )
    )

    fun specFor(skinId: WatcherSkinId): WatcherSkinSpec =
        specs[skinId] ?: specs.getValue(WatcherSkinId.BIG_EYES)

    fun resolvePalette(
        skinId: WatcherSkinId,
        tier: Int,
        avatarConfig: WatcherAvatarConfig
    ): SkinPalette {
        val spec = specFor(skinId)
        val base = spec.palettes[tier.coerceIn(0, 2)] ?: spec.palettes.getValue(0)
        if (skinId == WatcherSkinId.BOY_AVATAR || skinId == WatcherSkinId.GIRL_AVATAR) {
            return base.copy(
                brow = argb(avatarConfig.hairColor.baseHex),
                blush = argb(avatarConfig.skinTone.cheekHex)
            )
        }
        return base
    }
}
