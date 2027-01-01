package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BridgeKnowledge
import com.example.ui.theme.DnieperCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.SlateVoid
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridgeInfoSheet(
    language: AppLanguage,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.tabSpecs, strings.tabHistory, strings.tabControls)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateSurface,
        contentColor = TextPrimary,
        modifier = Modifier.testTag("bridge_info_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = strings.bridgeTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
            Text(
                text = strings.infoSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SunsetAmber,
            )

            Spacer(Modifier.height(14.dp))

            PrimaryTabRow(
                selectedTabIndex = tabIndex,
                containerColor = SlateSurface,
                contentColor = SunsetAmber,
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        },
                        selectedContentColor = SunsetAmber,
                        unselectedContentColor = TextSecondary,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (tabIndex) {
                    0 -> SpecsTab(language, strings)
                    1 -> HistoryTab(language, strings)
                    2 -> ControlsGuideTab(language, strings, onSelectLanguage)
                }
            }
        }
    }
}

@Composable
private fun SpecsTab(language: AppLanguage, strings: AppStrings) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateSurfaceHigh)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.blueprintTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = DnieperCyan,
                )
                Text(
                    text = if (language == AppLanguage.RU) "L ≈ 560 м  |  H ≈ 54 м" else "L ≈ 560 m  |  H ≈ 54 m",
                    style = MaterialTheme.typography.labelSmall,
                    color = SunsetAmber,
                )
            }
            Spacer(Modifier.height(10.dp))
            BridgeBlueprintCanvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(strings.blueprintLeftBank, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(strings.blueprintCenterLegend, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(strings.blueprintRightBank, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }

    BridgeKnowledge.specifications.forEachIndexed { idx, spec ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.label.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
                Text(
                    text = spec.detail.get(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = spec.value.get(language),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = SunsetAmber,
            )
        }
        if (idx < BridgeKnowledge.specifications.lastIndex) {
            HorizontalDivider(color = GlassBorder)
        }
    }
}

@Composable
private fun BridgeBlueprintCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val waterY = h * 0.86f
        val railY = h * 0.22f
        val roadY = h * 0.44f
        val leftX = w * 0.08f
        val rightX = w * 0.92f
        val spanW = (rightX - leftX) / 4f

        drawLine(
            color = DnieperCyan,
            start = Offset(0f, waterY),
            end = Offset(w, waterY),
            strokeWidth = 2.5f,
        )
        drawLine(color = DnieperCyan, start = Offset(0f, railY), end = Offset(w, railY), strokeWidth = 4f)
        drawLine(color = SunsetAmber, start = Offset(0f, roadY), end = Offset(w, roadY), strokeWidth = 3f)

        for (i in 0..4) {
            val px = leftX + spanW * i
            drawLine(
                color = TextPrimary.copy(alpha = 0.85f),
                start = Offset(px, railY),
                end = Offset(px, waterY + 4f),
                strokeWidth = if (i == 0 || i == 4) 7f else 5.5f,
                cap = StrokeCap.Round,
            )
        }

        for (i in 0 until 4) {
            val x0 = leftX + spanW * i
            val x1 = x0 + spanW
            val xm = (x0 + x1) * 0.5f
            val path = Path().apply {
                moveTo(x0, waterY - 8f)
                quadraticTo(xm, roadY - 22f, x1, waterY - 8f)
            }
            drawPath(path = path, color = SunsetAmber.copy(alpha = 0.9f), style = Stroke(width = 3.5f))

            for (c in 1..4) {
                val t = c / 5f
                val cx = x0 + spanW * t
                val u = t * 2f - 1f
                val archY = (roadY + 2f) + (waterY - 8f - (roadY + 2f)) * u * u
                drawLine(
                    color = TextSecondary.copy(alpha = 0.45f),
                    start = Offset(cx, railY),
                    end = Offset(cx, archY),
                    strokeWidth = 1.4f,
                )
            }
        }
    }
}

@Composable
private fun HistoryTab(language: AppLanguage, strings: AppStrings) {
    // Rich intro banner
    Text(
        text = strings.historyIntro,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
    )

    // Twin-bridge comparison card (New Dnieper vs Old Dnieper)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateSurfaceHigh)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = strings.twinBridgeCardTitle.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = DnieperCyan,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SunsetAmber.copy(alpha = 0.12f))
                    .padding(10.dp),
            ) {
                Text(strings.twinBridgeNewLabel, style = MaterialTheme.typography.titleSmall, color = SunsetAmber)
                Spacer(Modifier.height(2.dp))
                Text(strings.twinBridgeNewDesc, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DnieperCyan.copy(alpha = 0.12f))
                    .padding(10.dp),
            ) {
                Text(strings.twinBridgeOldLabel, style = MaterialTheme.typography.titleSmall, color = DnieperCyan)
                Spacer(Modifier.height(2.dp))
                Text(strings.twinBridgeOldDesc, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }
    }

    Spacer(Modifier.height(4.dp))

    // Expanded 9-milestone chronological timeline
    BridgeKnowledge.timeline.forEachIndexed { idx, item ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(if (item.highlight) 14.dp else 11.dp)
                        .clip(CircleShape)
                        .background(if (item.highlight) SunsetAmber else DnieperCyan),
                )
                if (idx < BridgeKnowledge.timeline.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(84.dp)
                            .background(GlassBorder),
                    )
                }
            }
            Column(modifier = Modifier.padding(bottom = 14.dp)) {
                Text(
                    text = item.year.get(language),
                    style = MaterialTheme.typography.labelSmall,
                    color = SunsetAmber,
                )
                Text(
                    text = item.title.get(language),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.summary.get(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }

    Spacer(Modifier.height(4.dp))

    Text(
        text = strings.keyFiguresTitle,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
    )

    BridgeKnowledge.historicalFacts.forEach { fact ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SlateSurfaceHigh)
                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            Text(fact.title.get(language), style = MaterialTheme.typography.titleSmall, color = SunsetAmber)
            Spacer(Modifier.height(3.dp))
            Text(fact.detail.get(language), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun ControlsGuideTab(
    language: AppLanguage,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    // Dedicated Language Selector Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SlateSurfaceHigh)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(strings.languageCardTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(strings.languageCardSubtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LanguageChoiceChip(
                label = "Русский (RU)",
                selected = language == AppLanguage.RU,
                testTag = "lang_option_ru",
                onClick = { onSelectLanguage(AppLanguage.RU) },
                modifier = Modifier.weight(1f),
            )
            LanguageChoiceChip(
                label = "English (EN)",
                selected = language == AppLanguage.EN,
                testTag = "lang_option_en",
                onClick = { onSelectLanguage(AppLanguage.EN) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    strings.controlsGuide.forEach { (title, desc) ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SlateSurfaceHigh)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = SunsetAmber)
            Spacer(Modifier.height(2.dp))
            Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun LanguageChoiceChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SunsetAmber else SlateSurface)
            .border(1.dp, if (selected) SunsetAmber else GlassBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) SlateVoid else TextPrimary,
        )
    }
}
