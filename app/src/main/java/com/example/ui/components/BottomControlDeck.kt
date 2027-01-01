package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.ui.BridgeUiState
import com.example.ui.CameraPreset
import com.example.ui.ExpandPanel
import com.example.ui.LayerToggles
import com.example.ui.LightingPreset
import com.example.ui.RenderMode
import com.example.ui.theme.DnieperCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderActive
import com.example.ui.theme.GlassPanelBg
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.SlateVoid
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetAmberContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BottomControlDeck(
    state: BridgeUiState,
    strings: AppStrings,
    onSelectPreset: (CameraPreset) -> Unit,
    onToggleExpandPanel: (ExpandPanel) -> Unit,
    onSetHour: (Float) -> Unit,
    onSelectLightingPreset: (LightingPreset) -> Unit,
    onSetWaveIntensity: (Float) -> Unit,
    onSetTrafficSpeed: (Float) -> Unit,
    onSetRenderMode: (RenderMode) -> Unit,
    onUpdateLayers: ((LayerToggles) -> LayerToggles) -> Unit,
    onOpenInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = state.expandPanel == ExpandPanel.LIGHTING,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                LightingDrawer(
                    strings = strings,
                    hourOfDay = state.hourOfDay,
                    waveIntensity = state.waveIntensity,
                    trafficSpeed = state.trafficSpeed,
                    autoSunCycle = state.layers.autoSunCycle,
                    onSetHour = onSetHour,
                    onSelectPreset = onSelectLightingPreset,
                    onSetWave = onSetWaveIntensity,
                    onSetTrafficSpeed = onSetTrafficSpeed,
                    onToggleAutoSun = { enabled ->
                        onUpdateLayers { it.copy(autoSunCycle = enabled) }
                    },
                )
            }

            AnimatedVisibility(
                visible = state.expandPanel == ExpandPanel.MODES,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                ModesAndLayersDrawer(
                    strings = strings,
                    activeMode = state.renderMode,
                    layers = state.layers,
                    onSelectMode = onSetRenderMode,
                    onUpdateLayers = onUpdateLayers,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CameraPreset.entries.forEach { preset ->
                    val active = state.activePreset == preset
                    val shape = RoundedCornerShape(16.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(shape)
                            .background(if (active) SunsetAmber else GlassPanelBg)
                            .border(1.dp, if (active) SunsetAmber else GlassBorder, shape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = SlateVoid),
                                onClick = { onSelectPreset(preset) },
                            )
                            .padding(horizontal = 14.dp)
                            .testTag("preset_chip_${preset.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (preset == CameraPreset.DRONE_TOUR) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayCircle,
                                    contentDescription = null,
                                    tint = if (active) SlateVoid else SunsetAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = presetLabel(preset, strings),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (active) SlateVoid else TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(GlassPanelElevated)
                    .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockActionItem(
                    label = strings.dockLight,
                    icon = if (state.expandPanel == ExpandPanel.LIGHTING) Icons.Filled.WbSunny else Icons.Outlined.WbSunny,
                    active = state.expandPanel == ExpandPanel.LIGHTING,
                    testTag = "dock_lighting_button",
                    onClick = { onToggleExpandPanel(ExpandPanel.LIGHTING) },
                )
                DockActionItem(
                    label = strings.dockModes,
                    icon = if (state.expandPanel == ExpandPanel.MODES) Icons.Filled.Layers else Icons.Outlined.Layers,
                    active = state.expandPanel == ExpandPanel.MODES,
                    testTag = "dock_modes_button",
                    onClick = { onToggleExpandPanel(ExpandPanel.MODES) },
                )
                DockActionItem(
                    label = if (state.layers.gyroParallax) strings.dockGyroOn else strings.dockGyro,
                    icon = Icons.Outlined.ScreenRotation,
                    active = state.layers.gyroParallax,
                    testTag = "dock_gyro_button",
                    onClick = { onUpdateLayers { it.copy(gyroParallax = !it.gyroParallax) } },
                )
                DockActionItem(
                    label = strings.dockTour,
                    icon = Icons.Outlined.Explore,
                    active = state.activePreset == CameraPreset.DRONE_TOUR,
                    testTag = "dock_tour_button",
                    onClick = { onSelectPreset(CameraPreset.DRONE_TOUR) },
                )
                DockActionItem(
                    label = strings.dockInfo,
                    icon = if (state.showInfoSheet) Icons.Filled.Info else Icons.Outlined.Info,
                    active = state.showInfoSheet,
                    testTag = "dock_info_button",
                    onClick = onOpenInfo,
                )
            }
        }
    }
}

private fun presetLabel(preset: CameraPreset, strings: AppStrings): String = when (preset) {
    CameraPreset.PANORAMA -> strings.presetPanorama
    CameraPreset.PROFILE -> strings.presetProfile
    CameraPreset.UNDER_ARCH -> strings.presetUnderArch
    CameraPreset.TWO_DECKS -> strings.presetTwoDecks
    CameraPreset.KHORTYTSIA -> strings.presetKhortytsia
    CameraPreset.DRONE_TOUR -> strings.presetDroneTour
}

private fun lightingLabel(preset: LightingPreset, strings: AppStrings): String = when (preset) {
    LightingPreset.MORNING -> strings.lightMorning
    LightingPreset.NOON -> strings.lightNoon
    LightingPreset.SUNSET -> strings.lightSunset
    LightingPreset.NIGHT -> strings.lightNight
}

private fun renderModeLabel(mode: RenderMode, strings: AppStrings): String = when (mode) {
    RenderMode.REALISTIC -> strings.modeRealistic
    RenderMode.WIREFRAME -> strings.modeWireframe
    RenderMode.STRESS -> strings.modeStress
    RenderMode.CUTAWAY -> strings.modeCutaway
}

private fun renderModeHint(mode: RenderMode, strings: AppStrings): String = when (mode) {
    RenderMode.REALISTIC -> strings.modeRealisticHint
    RenderMode.WIREFRAME -> strings.modeWireframeHint
    RenderMode.STRESS -> strings.modeStressHint
    RenderMode.CUTAWAY -> strings.modeCutawayHint
}

@Composable
private fun DockActionItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(if (active) SunsetAmberContainer else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = SunsetAmber),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) SunsetAmber else TextSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) SunsetAmber else TextPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun LightingDrawer(
    strings: AppStrings,
    hourOfDay: Float,
    waveIntensity: Float,
    trafficSpeed: Float,
    autoSunCycle: Boolean,
    onSetHour: (Float) -> Unit,
    onSelectPreset: (LightingPreset) -> Unit,
    onSetWave: (Float) -> Unit,
    onSetTrafficSpeed: (Float) -> Unit,
    onToggleAutoSun: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(GlassPanelElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.lightingTitle,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Text(
                text = formatHour(hourOfDay),
                style = MaterialTheme.typography.labelSmall,
                color = SunsetAmber,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LightingPreset.entries.forEach { preset ->
                FilterChip(
                    selected = kotlin.math.abs(hourOfDay - preset.hour) < 1.2f && !autoSunCycle,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(lightingLabel(preset, strings), style = MaterialTheme.typography.bodySmall, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SunsetAmber,
                        selectedLabelColor = SlateVoid,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("light_preset_${preset.name.lowercase()}"),
                )
            }
        }

        Slider(
            value = hourOfDay,
            onValueChange = onSetHour,
            valueRange = 0f..24f,
            colors = SliderDefaults.colors(
                thumbColor = SunsetAmber,
                activeTrackColor = SunsetAmber,
            ),
            modifier = Modifier.testTag("time_of_day_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.wavesLabel} (${(waveIntensity * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Slider(
                    value = waveIntensity,
                    onValueChange = onSetWave,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = DnieperCyan,
                        activeTrackColor = DnieperCyan,
                    ),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.speedLabel} (${String.format("%.1f", trafficSpeed)}x)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Slider(
                    value = trafficSpeed,
                    onValueChange = onSetTrafficSpeed,
                    valueRange = 0f..2.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = SunsetAmber,
                        activeTrackColor = SunsetAmber,
                    ),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.autoSunCycle,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
            )
            Switch(
                checked = autoSunCycle,
                onCheckedChange = onToggleAutoSun,
                colors = SwitchDefaults.colors(checkedTrackColor = SunsetAmber),
                modifier = Modifier.testTag("auto_sun_switch"),
            )
        }
    }
}

@Composable
private fun ModesAndLayersDrawer(
    strings: AppStrings,
    activeMode: RenderMode,
    layers: LayerToggles,
    onSelectMode: (RenderMode) -> Unit,
    onUpdateLayers: ((LayerToggles) -> LayerToggles) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(GlassPanelElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = strings.renderModeTitle,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RenderMode.entries.forEach { mode ->
                val selected = mode == activeMode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) SunsetAmberContainer else GlassPanelBg)
                        .border(1.dp, if (selected) GlassBorderActive else GlassBorder, RoundedCornerShape(12.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("render_mode_${mode.name.lowercase()}"),
                ) {
                    Text(
                        text = renderModeLabel(mode, strings),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (selected) SunsetAmber else TextPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        Text(
            text = renderModeHint(activeMode, strings),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )

        Text(
            text = strings.layersTitle,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LayerChip(strings.layerTrain, layers.showTrain) { onUpdateLayers { it.copy(showTrain = !it.showTrain) } }
            LayerChip(strings.layerTraffic, layers.showTraffic) { onUpdateLayers { it.copy(showTraffic = !it.showTraffic) } }
            LayerChip(strings.layerLandscape, layers.showWaterAndLandscape) {
                onUpdateLayers { it.copy(showWaterAndLandscape = !it.showWaterAndLandscape) }
            }
            LayerChip(strings.layerBargeBirds, layers.showBargeAndBirds) {
                onUpdateLayers { it.copy(showBargeAndBirds = !it.showBargeAndBirds) }
            }
            LayerChip(strings.layerPins, layers.showHotspots) { onUpdateLayers { it.copy(showHotspots = !it.showHotspots) } }
        }
    }
}

@Composable
private fun LayerChip(label: String, checked: Boolean, onToggle: () -> Unit) {
    FilterChip(
        selected = checked,
        onClick = onToggle,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = DnieperCyan.copy(alpha = 0.25f),
            selectedLabelColor = DnieperCyan,
        ),
    )
}
