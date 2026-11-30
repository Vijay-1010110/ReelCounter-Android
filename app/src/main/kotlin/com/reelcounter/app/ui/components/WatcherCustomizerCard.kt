package com.reelcounter.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelcounter.app.domain.detection.DeviceCapabilityInfo
import com.reelcounter.app.domain.model.AvatarBoyHair
import com.reelcounter.app.domain.model.AvatarFaceFeature
import com.reelcounter.app.domain.model.AvatarFaceShape
import com.reelcounter.app.domain.model.AvatarGirlHair
import com.reelcounter.app.domain.model.AvatarHairColor
import com.reelcounter.app.domain.model.AvatarSkinTone
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.domain.model.WatcherExpression
import com.reelcounter.app.domain.model.WatcherSkinCategory
import com.reelcounter.app.domain.model.WatcherSkinId
import com.reelcounter.app.ui.theme.EmeraldAccent

@Composable
fun WatcherCustomizerCard(
    appearance: WatcherAppearancePrefs,
    deviceCapability: DeviceCapabilityInfo? = null,
    osBatterySaverActive: Boolean = false,
    onUpdateAppearance: (WatcherAppearancePrefs) -> Unit
) {
    var selectedCategory by remember(appearance.skinId) {
        mutableStateOf(appearance.skinId.category)
    }
    var previewExpression by remember { mutableStateOf(WatcherExpression.CALM) }
    var scrollTrigger by remember { mutableIntStateOf(0) }
    var pointerActive by remember { mutableStateOf(false) }
    var pointerGazeX by remember { mutableFloatStateOf(0f) }
    var pointerGazeY by remember { mutableFloatStateOf(0f) }
    var boxOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var boxCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val normRadiusPx = remember(density) { with(density) { 72.dp.toPx() } }

    CleanCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WATCHER COMPANION",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = appearance.skinId.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldAccent
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live character preview & test controls (tracks finger gaze on touch/drag)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    boxOriginInRoot = coords.positionInRoot()
                }
                .pointerInput(normRadiusPx) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val activeChange = event.changes.firstOrNull { it.pressed }
                            if (activeChange != null) {
                                val pointerInRoot = boxOriginInRoot + activeChange.position
                                val center = if (boxCenterInRoot == Offset.Zero) pointerInRoot else boxCenterInRoot
                                pointerGazeX = ((pointerInRoot.x - center.x) / normRadiusPx).coerceIn(-1f, 1f)
                                pointerGazeY = ((pointerInRoot.y - center.y) / normRadiusPx).coerceIn(-1f, 1f)
                                pointerActive = true
                            } else {
                                pointerActive = false
                                break
                            }
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                WatcherEmoji(
                    skinId = appearance.skinId,
                    expression = previewExpression,
                    avatarConfig = appearance.avatarConfig,
                    reelScrollTrigger = scrollTrigger,
                    optimized = appearance.effectiveOptimized(osBatterySaverActive),
                    pointerGazeX = pointerGazeX,
                    pointerGazeY = pointerGazeY,
                    pointerActive = pointerActive,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(76.dp)
                        .onGloballyPositioned { coords ->
                            val origin = coords.positionInRoot()
                            boxCenterInRoot = Offset(
                                origin.x + coords.size.width * 0.5f,
                                origin.y + coords.size.height * 0.5f
                            )
                        }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = previewExpression.label,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = previewExpression.hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { scrollTrigger += 1 }) {
                        Text("Scroll ↑")
                    }
                    TextButton(
                        onClick = {
                            val list = WatcherExpression.entries
                            val next = (list.indexOf(previewExpression) + 1) % list.size
                            previewExpression = list[next]
                        }
                    ) {
                        Text("Next Mood")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val effectiveOpt = appearance.effectiveOptimized(osBatterySaverActive)
            val hardwareBadge = buildString {
                append(deviceCapability?.displayLabel ?: "Device")
                val ramGb = deviceCapability?.approxRamGb ?: 0
                if (ramGb > 0) append(" ($ramGb GB)")
            }
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(text = "Low-Battery Render Mode", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = when {
                        osBatterySaverActive ->
                            "Phone Battery Saver is ON — Bloom paused to save power"
                        !effectiveOpt ->
                            "$hardwareBadge · Bloom halo & rich effects ON"
                        else ->
                            "$hardwareBadge · Flat battery-saver pass"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = effectiveOpt,
                enabled = !osBatterySaverActive,
                onCheckedChange = { opt ->
                    onUpdateAppearance(
                        appearance.copy(
                            optimizedMode = opt,
                            userOverrodeRenderMode = true
                        )
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Skin Category Tabs (scrollable across all 6 categories)
        SegmentedFilterRow(
            options = WatcherSkinCategory.entries.map { it.label },
            selectedIndex = WatcherSkinCategory.entries.indexOf(selectedCategory),
            onSelect = { idx -> selectedCategory = WatcherSkinCategory.entries[idx] },
            modifier = Modifier.fillMaxWidth(),
            scrollable = true
        )

        // Special App-Logo Case: Auto-Match only applies to the Social Logos category
        if (selectedCategory == WatcherSkinCategory.SOCIAL) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Auto-Match App Logo",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Automatically match the active social app logo on the island",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = appearance.autoMatchActiveApp &&
                            appearance.skinId.category == WatcherSkinCategory.SOCIAL,
                        onCheckedChange = { enabled ->
                            val nextSkin = if (enabled && appearance.skinId.category != WatcherSkinCategory.SOCIAL) {
                                WatcherSkinId.SOCIAL_INSTAGRAM
                            } else {
                                appearance.skinId
                            }
                            onUpdateAppearance(
                                appearance.copy(skinId = nextSkin, autoMatchActiveApp = enabled)
                            )
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Skins within selected category
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WatcherSkinId.byCategory(selectedCategory).forEach { skin ->
                val isSelected = appearance.skinId == skin
                Surface(
                    modifier = Modifier.clickable {
                        val keepAuto = selectedCategory == WatcherSkinCategory.SOCIAL && appearance.autoMatchActiveApp
                        onUpdateAppearance(
                            appearance.copy(skinId = skin, autoMatchActiveApp = keepAuto)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        EmeraldAccent.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) EmeraldAccent else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        WatcherEmoji(
                            skinId = skin,
                            expression = previewExpression,
                            avatarConfig = appearance.avatarConfig,
                            optimized = true,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = skin.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) EmeraldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Human Face Variations for Boy / Girl Watcher
        if (appearance.skinId == WatcherSkinId.BOY_AVATAR || appearance.skinId == WatcherSkinId.GIRL_AVATAR) {
            val isGirl = appearance.skinId == WatcherSkinId.GIRL_AVATAR
            val av = appearance.avatarConfig

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "FACE VARIATIONS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Skin Tone Swatches
            Text("Skin Tone", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarSkinTone.entries.forEach { tone ->
                    ColorSwatchCircle(
                        color = Color(tone.baseHex or 0xFF000000L),
                        selected = av.skinTone == tone,
                        onClick = {
                            onUpdateAppearance(appearance.copy(avatarConfig = av.copy(skinTone = tone)))
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Hair Color Swatches
            Text("Hair Color", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarHairColor.entries.forEach { hc ->
                    ColorSwatchCircle(
                        color = Color(hc.baseHex or 0xFF000000L),
                        selected = av.hairColor == hc,
                        onClick = {
                            onUpdateAppearance(appearance.copy(avatarConfig = av.copy(hairColor = hc)))
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Face Shape Chips
            OptionChipRow(
                title = "Face Structure",
                items = AvatarFaceShape.entries.map { it.label },
                selectedIndex = AvatarFaceShape.entries.indexOf(av.faceShape),
                onSelect = { idx ->
                    onUpdateAppearance(
                        appearance.copy(avatarConfig = av.copy(faceShape = AvatarFaceShape.entries[idx]))
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Hair Style Chips
            if (isGirl) {
                OptionChipRow(
                    title = "Hair Style",
                    items = AvatarGirlHair.entries.map { it.label },
                    selectedIndex = AvatarGirlHair.entries.indexOf(av.girlHair),
                    onSelect = { idx ->
                        onUpdateAppearance(
                            appearance.copy(avatarConfig = av.copy(girlHair = AvatarGirlHair.entries[idx]))
                        )
                    }
                )
            } else {
                OptionChipRow(
                    title = "Hair Style",
                    items = AvatarBoyHair.entries.map { it.label },
                    selectedIndex = AvatarBoyHair.entries.indexOf(av.boyHair),
                    onSelect = { idx ->
                        onUpdateAppearance(
                            appearance.copy(avatarConfig = av.copy(boyHair = AvatarBoyHair.entries[idx]))
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Features / Glasses
            OptionChipRow(
                title = "Features & Glasses",
                items = AvatarFaceFeature.entries.map { it.label },
                selectedIndex = AvatarFaceFeature.entries.indexOf(av.faceFeature),
                onSelect = { idx ->
                    onUpdateAppearance(
                        appearance.copy(avatarConfig = av.copy(faceFeature = AvatarFaceFeature.entries[idx]))
                    )
                }
            )
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) EmeraldAccent else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable { onClick() }
    )
}

@Composable
private fun OptionChipRow(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Surface(
                    modifier = Modifier.clickable { onSelect(idx) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) {
                        EmeraldAccent.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) EmeraldAccent else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) EmeraldAccent else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
