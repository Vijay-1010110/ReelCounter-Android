package com.reelcounter.app.domain.model

enum class WatcherExpression(
    val id: String,
    val label: String,
    val hint: String
) {
    CALM("calm", "Calm", "0–5 reels · Relaxed watching"),
    WATCHING("watching", "Locked In", "Tracking the feed"),
    AMUSED("amused", "Amused", "Cheerful"),
    SURPRISED("surprised", "Whoa!", "Fast swipe / App opened"),
    SUSPICIOUS("suspicious", "Side-Eye", "12+ reels · Judging gently"),
    TIRED("tired", "Tired", "75% limit · Low energy"),
    DROWSY("drowsy", "Want to Sleep", "Idle 20s+ · Nodding off"),
    SLEEPING("sleeping", "Sleeping", "Idle 45s+ · Resting"),
    WORRIED("worried", "Concerned", "85% limit · Nudge"),
    FRUSTRATED("frustrated", "Frustrated", "Over limit · Tense"),
    ANGRY("angry", "Angry", "Over limit binge · Stop scrolling"),
    DIZZY("dizzy", "Hypnotized", "25+ reels · Trance"),
    LOVE("love", "Goal Kept!", "Ended under limit · Proud");

    companion object {
        fun fromId(id: String?): WatcherExpression =
            entries.firstOrNull { it.id == id } ?: CALM
    }
}

enum class WatcherSkinCategory(val id: String, val label: String) {
    SOCIAL("social", "Social Logos"),
    SPORTS("sports", "Sports"),
    FACE("face", "Face"),
    BRILLIANT("brilliant", "Brilliant"),
    EMOJI("emoji", "Emoji"),
    COMPANION("companion", "Companions")
}

enum class WatcherSkinId(
    val id: String,
    val displayName: String,
    val badge: String,
    val category: WatcherSkinCategory
) {
    // Social Logos (10)
    SOCIAL_INSTAGRAM("social-instagram", "Instagram", "IG Logo", WatcherSkinCategory.SOCIAL),
    SOCIAL_YOUTUBE("social-youtube", "YouTube", "YT Logo", WatcherSkinCategory.SOCIAL),
    SOCIAL_TIKTOK("social-tiktok", "TikTok", "TT Note", WatcherSkinCategory.SOCIAL),
    SOCIAL_FACEBOOK("social-facebook", "Facebook", "FB Logo", WatcherSkinCategory.SOCIAL),
    SOCIAL_SNAPCHAT("social-snapchat", "Snapchat", "SC Logo", WatcherSkinCategory.SOCIAL),
    SOCIAL_X("social-x", "X (Twitter)", "X Logo", WatcherSkinCategory.SOCIAL),
    SOCIAL_REDDIT("social-reddit", "Reddit", "Snoo", WatcherSkinCategory.SOCIAL),
    SOCIAL_THREADS("social-threads", "Threads", "TH Logo", WatcherSkinCategory.SOCIAL),
    SOCIAL_LINKEDIN("social-linkedin", "LinkedIn", "IN Logo", WatcherSkinCategory.SOCIAL),
    SOCIAL_PINTEREST("social-pinterest", "Pinterest", "PI Logo", WatcherSkinCategory.SOCIAL),

    // Sports (6)
    SPORT_FOOTBALL("sport-football", "Football", "Soccer", WatcherSkinCategory.SPORTS),
    SPORT_BASKETBALL("sport-basketball", "Basketball", "Hoops", WatcherSkinCategory.SPORTS),
    SPORT_CRICKET_BAT("sport-cricket-bat", "Cricket Bat", "Willow", WatcherSkinCategory.SPORTS),
    SPORT_TENNIS("sport-tennis", "Tennis Ball", "Court", WatcherSkinCategory.SPORTS),
    SPORT_BASEBALL("sport-baseball", "Baseball", "Diamond", WatcherSkinCategory.SPORTS),
    SPORT_TROPHY("sport-trophy", "Gold Trophy", "Win", WatcherSkinCategory.SPORTS),

    // Face (2)
    BOY_AVATAR("boy-avatar", "Boy Watcher", "Character", WatcherSkinCategory.FACE),
    GIRL_AVATAR("girl-avatar", "Girl Watcher", "Character", WatcherSkinCategory.FACE),

    // Brilliant (3)
    BRILLIANT_GEO("brilliant-geo", "Brilliant PIX", "Geometric", WatcherSkinCategory.BRILLIANT),
    BRILLIANT_SPARK("brilliant-spark", "Brilliant Puzzle", "Octagon", WatcherSkinCategory.BRILLIANT),
    MATTE_MINIMAL("matte-minimal", "Minimal Pill", "UI Native", WatcherSkinCategory.BRILLIANT),

    // Emoji (3)
    BIG_EYES("big-eyes", "Big-Eye Watcher", "26dp Ready", WatcherSkinCategory.EMOJI),
    CLASSIC_ORB("classic-orb", "Classic 3D Orb", "Orb", WatcherSkinCategory.EMOJI),
    LEGACY_FLAT("legacy-flat", "Legacy Flat", "Classic", WatcherSkinCategory.EMOJI),

    // Companions (5)
    SQUISHY_BLOB("squishy-blob", "Squishy Blob", "Organic", WatcherSkinCategory.COMPANION),
    CYBER_BOT("cyber-bot", "Cyber Visor Bot", "LED", WatcherSkinCategory.COMPANION),
    NEKO_CAT("neko-cat", "Neko Watcher", "Cat", WatcherSkinCategory.COMPANION),
    GHOST_BOO("ghost-boo", "Spirit Boo", "Playful", WatcherSkinCategory.COMPANION),
    FROSTED_GLASS("frosted-glass", "Glass Lens", "Translucent", WatcherSkinCategory.COMPANION);

    companion object {
        private val packageToSocialSkin: Map<String, WatcherSkinId> = mapOf(
            "com.instagram.android" to SOCIAL_INSTAGRAM,
            "com.google.android.youtube" to SOCIAL_YOUTUBE,
            "com.zhiliaoapp.musically" to SOCIAL_TIKTOK,
            "com.ss.android.ugc.trill" to SOCIAL_TIKTOK,
            "com.facebook.katana" to SOCIAL_FACEBOOK,
            "com.snapchat.android" to SOCIAL_SNAPCHAT,
            "com.twitter.android" to SOCIAL_X,
            "com.reddit.frontpage" to SOCIAL_REDDIT,
            "com.instagram.barcelona" to SOCIAL_THREADS,
            "com.linkedin.android" to SOCIAL_LINKEDIN,
            "com.pinterest" to SOCIAL_PINTEREST
        )

        fun fromId(id: String?): WatcherSkinId =
            entries.firstOrNull { it.id == id } ?: BIG_EYES

        fun byCategory(category: WatcherSkinCategory): List<WatcherSkinId> =
            entries.filter { it.category == category }

        fun socialLogoForPackage(packageName: String?): WatcherSkinId? =
            if (packageName.isNullOrBlank()) null else packageToSocialSkin[packageName]
    }
}

enum class IslandMetricDisplayMode(val id: String, val label: String) {
    ACCUMULATED_TODAY("accumulated", "Accumulated Today"),
    CURRENT_SESSION("session", "Current Session");

    companion object {
        fun fromId(id: String?, default: IslandMetricDisplayMode): IslandMetricDisplayMode =
            entries.firstOrNull { it.id == id } ?: default
    }
}

enum class AppThemeMode(val id: String, val label: String) {
    CLEAN_LIGHT("light", "Clean Light"),
    WARM_PAPER("warm", "Warm Paper"),
    MIDNIGHT_DARK("dark", "Midnight Dark"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: CLEAN_LIGHT
    }
}

enum class AvatarSkinTone(val id: String, val label: String, val baseHex: Long, val shadowHex: Long, val cheekHex: Long) {
    PORCELAIN("porcelain", "Porcelain", 0xFFFFE9DA, 0xFFF4C9B0, 0xFFFB7185),
    LIGHT("light", "Light", 0xFFFFE0C8, 0xFFF0BC99, 0xFFFB7185),
    WARM("warm", "Warm", 0xFFF6C8A0, 0xFFDC9F6E, 0xFFF472B6),
    OLIVE("olive", "Olive", 0xFFE3B887, 0xFFC29460, 0xFFE11D48),
    GOLDEN("golden", "Golden", 0xFFDCA26E, 0xFFBA7E48, 0xFFE11D48),
    CARAMEL("caramel", "Caramel", 0xFFAC7248, 0xFF88522D, 0xFFE11D48),
    DEEP("deep", "Deep", 0xFF73462C, 0xFF522D18, 0xFFFB7185);

    companion object {
        fun fromId(id: String?): AvatarSkinTone =
            entries.firstOrNull { it.id == id } ?: WARM
    }
}

enum class AvatarHairColor(val id: String, val label: String, val baseHex: Long, val hiHex: Long) {
    CHARCOAL("charcoal", "Black", 0xFF1D2028, 0xFF343947),
    CHESTNUT("chestnut", "Brown", 0xFF5E3724, 0xFF7E4B33),
    AUBURN("auburn", "Auburn", 0xFF9E3C1E, 0xFFC0502D),
    BLONDE("blonde", "Blonde", 0xFFD8A33E, 0xFFEEBE61),
    SILVER("silver", "Silver", 0xFFCBD5E1, 0xFFF1F5F9),
    INDIGO("indigo", "Indigo", 0xFF3B429F, 0xFF5B64CA),
    ROSE("rose", "Rose", 0xFFDB2777, 0xFFF472B6);

    companion object {
        fun fromId(id: String?): AvatarHairColor =
            entries.firstOrNull { it.id == id } ?: CHARCOAL
    }
}

enum class AvatarFaceShape(val id: String, val label: String) {
    ROUND("round", "Round"),
    OVAL("oval", "Oval"),
    SQUARE("square", "Square Jaw"),
    HEART("heart", "Heart Chin"),
    DIAMOND("diamond", "Diamond"),
    CHUBBY("chubby", "Chubby");

    companion object {
        fun fromId(id: String?): AvatarFaceShape =
            entries.firstOrNull { it.id == id } ?: ROUND
    }
}

enum class AvatarFaceFeature(val id: String, val label: String) {
    NONE("none", "Clean"),
    FRECKLES("freckles", "Freckles"),
    ROUND_GLASSES("round-glasses", "Round Glasses"),
    SQUARE_GLASSES("square-glasses", "Square Glasses"),
    HEADBAND("headband", "Headband");

    companion object {
        fun fromId(id: String?): AvatarFaceFeature =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class AvatarBoyHair(val id: String, val label: String) {
    SPIKY("spiky", "Spiky Crop"),
    SIDE_PART("side-part", "Side Part"),
    QUIFF("quiff", "Quiff"),
    CURTAINS("curtains", "Wavy Curtain"),
    CURLY("curly", "Curly Puff"),
    FRINGE("fringe", "Messy Fringe"),
    BUZZ("buzz", "Clean Buzz"),
    BEANIE("beanie", "Knit Beanie");

    companion object {
        fun fromId(id: String?): AvatarBoyHair =
            entries.firstOrNull { it.id == id } ?: SPIKY
    }
}

enum class AvatarGirlHair(val id: String, val label: String) {
    BOB("bob", "Sleek Bob"),
    PONYTAIL("ponytail", "High Ponytail"),
    BUNS("buns", "Space Buns"),
    PIGTAILS("pigtails", "Twin Pigtails"),
    BRAID("braid", "Side Braid"),
    LONG_WAVY("long-wavy", "Long Wavy"),
    PIXIE("pixie", "Pixie Cut"),
    CURLY_HALO("curly-halo", "Curly Halo");

    companion object {
        fun fromId(id: String?): AvatarGirlHair =
            entries.firstOrNull { it.id == id } ?: BOB
    }
}

data class WatcherAvatarConfig(
    val skinTone: AvatarSkinTone = AvatarSkinTone.WARM,
    val hairColor: AvatarHairColor = AvatarHairColor.CHARCOAL,
    val faceShape: AvatarFaceShape = AvatarFaceShape.ROUND,
    val faceFeature: AvatarFaceFeature = AvatarFaceFeature.NONE,
    val boyHair: AvatarBoyHair = AvatarBoyHair.SPIKY,
    val girlHair: AvatarGirlHair = AvatarGirlHair.BOB
)

data class WatcherAppearancePrefs(
    val skinId: WatcherSkinId = WatcherSkinId.BIG_EYES,
    val avatarConfig: WatcherAvatarConfig = WatcherAvatarConfig(),
    val optimizedMode: Boolean = true,
    val userOverrodeRenderMode: Boolean = false,
    val autoMatchActiveApp: Boolean = false,
    val appSpecificSkins: Map<String, WatcherSkinId> = emptyMap(),
    val islandTimeMode: IslandMetricDisplayMode = IslandMetricDisplayMode.ACCUMULATED_TODAY,
    val islandReelMode: IslandMetricDisplayMode = IslandMetricDisplayMode.ACCUMULATED_TODAY,
    val themeMode: AppThemeMode = AppThemeMode.CLEAN_LIGHT
) {
    val optimizedRender: Boolean
        get() = optimizedMode

    fun effectiveOptimized(osBatterySaverActive: Boolean): Boolean =
        osBatterySaverActive || optimizedMode

    /**
     * Floating Dynamic Island overlay precedence:
     * 1. Explicit per-app custom emoji override (`appSpecificSkins[packageName]`)
     * 2. Active social app logo skin if `autoMatchActiveApp` is enabled for the Social Logos category
     * 3. Global default skin (`skinId`)
     */
    fun resolveSkinForPackage(packageName: String?): WatcherSkinId {
        if (!packageName.isNullOrBlank()) {
            val canonical = com.reelcounter.app.domain.detection.TrackedAppCatalog.canonicalPackage(packageName)
            appSpecificSkins[packageName]?.let { return it }
            appSpecificSkins[canonical]?.let { return it }
            if (autoMatchActiveApp && skinId.category == WatcherSkinCategory.SOCIAL) {
                WatcherSkinId.socialLogoForPackage(packageName)?.let { return it }
            }
        }
        return skinId
    }

    /**
     * In-app lists (Most Used Today, Live status section, Tracked Apps) ALWAYS display
     * the app's associated icon (explicit per-app emoji override or built-in social logo),
     * regardless of whatever global skin is selected for the floating Dynamic Island.
     */
    fun resolveInAppSkinForPackage(packageName: String?): WatcherSkinId {
        if (!packageName.isNullOrBlank()) {
            val canonical = com.reelcounter.app.domain.detection.TrackedAppCatalog.canonicalPackage(packageName)
            appSpecificSkins[packageName]?.let { return it }
            appSpecificSkins[canonical]?.let { return it }
            WatcherSkinId.socialLogoForPackage(packageName)?.let { return it }
        }
        return skinId
    }
}
