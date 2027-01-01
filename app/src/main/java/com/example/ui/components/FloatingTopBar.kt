package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.ui.RenderMode
import com.example.ui.theme.DnieperCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanelBg
import com.example.ui.theme.SlateVoid
import com.example.ui.theme.StressHigh
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FloatingTopBar(
    language: AppLanguage,
    strings: AppStrings,
    showPins: Boolean,
    hudHidden: Boolean,
    renderMode: RenderMode,
    hourOfDay: Float,
    trainLoadTons: Int,
    roadLoadTons: Int,
    activeSpanIndex: Int,
    onToggleLanguage: () -> Unit,
    onTogglePins: () -> Unit,
    onShareSnapshot: () -> Unit,
    onResetCamera: () -> Unit,
    onToggleHud: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            AnimatedVisibility(
                visible = !hudHidden,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(GlassPanelBg)
                        .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                ) {
                    Column {
                        Text(
                            text = strings.bridgeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.bridgeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatHour(hourOfDay),
                                style = MaterialTheme.typography.labelSmall,
                                color = SunsetAmber,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassPanelBg)
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)),
            ) {
                if (!hudHidden) {
                    // Instant RU / EN switch pill with 48.dp touch target
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(start = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SunsetAmber.copy(alpha = 0.2f))
                            .border(1.dp, SunsetAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = SunsetAmber),
                                onClick = onToggleLanguage,
                            )
                            .semantics { contentDescription = strings.cdSwitchLanguage }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("toggle_language_button"),
                    ) {
                        Text(
                            text = language.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SunsetAmber,
                        )
                    }
                    IconButton(
                        onClick = onTogglePins,
                        modifier = Modifier.testTag("toggle_pins_button"),
                    ) {
                        Icon(
                            imageVector = if (showPins) Icons.Filled.LocationOn else Icons.Outlined.LocationOff,
                            contentDescription = strings.cdTogglePins,
                            tint = if (showPins) SunsetAmber else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onShareSnapshot,
                        modifier = Modifier.testTag("share_snapshot_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = strings.cdShareSnapshot,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onResetCamera,
                        modifier = Modifier.testTag("reset_camera_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusWeak,
                            contentDescription = strings.cdResetCamera,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onToggleHud,
                    modifier = Modifier.testTag("toggle_hud_button"),
                ) {
                    Icon(
                        imageVector = if (hudHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = strings.cdToggleHud,
                        tint = if (hudHidden) SunsetAmber else TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Compact engineering telemetry chip when Stress / Cutaway mode is active
        AnimatedVisibility(
            visible = !hudHidden && (renderMode == RenderMode.STRESS || renderMode == RenderMode.CUTAWAY),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassPanelBg)
                    .border(
                        1.dp,
                        if (renderMode == RenderMode.STRESS) StressHigh.copy(alpha = 0.45f) else DnieperCyan.copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                if (renderMode == RenderMode.STRESS) {
                    val unitT = if (language == AppLanguage.RU) "т" else "t"
                    Text(
                        text = "${strings.loadModelLabel} • ${strings.spanLabel} $activeSpanIndex",
                        style = MaterialTheme.typography.labelSmall,
                        color = StressHigh,
                    )
                    Text(
                        text = "${strings.railShort}: $trainLoadTons $unitT  ${strings.roadShort}: $roadLoadTons $unitT",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                } else {
                    Text(
                        text = strings.tierRail,
                        style = MaterialTheme.typography.labelSmall,
                        color = DnieperCyan,
                    )
                    Text(
                        text = strings.tierRoad,
                        style = MaterialTheme.typography.labelSmall,
                        color = SunsetAmber,
                    )
                    Text(
                        text = strings.tierArches,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

fun formatHour(hour: Float): String {
    val totalMin = (((hour % 24f) + 24f) % 24f * 60f).toInt()
    val h = (totalMin / 60) % 24
    val m = totalMin % 60
    return "%02d:%02d".format(h, m)
}
