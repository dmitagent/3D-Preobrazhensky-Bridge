package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BridgeHotspot
import com.example.ui.theme.DnieperCyan
import com.example.ui.theme.GlassBorderActive
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.SlateVoid
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HotspotDetailCard(
    hotspot: BridgeHotspot,
    language: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(GlassPanelElevated)
            .border(1.dp, GlassBorderActive, RoundedCornerShape(22.dp))
            .padding(16.dp)
            .testTag("hotspot_detail_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(SunsetAmber),
                ) {
                    Text(
                        text = hotspot.number.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SlateVoid,
                    )
                }
                Column {
                    Text(
                        text = hotspot.category.get(language).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = DnieperCyan,
                    )
                    Text(
                        text = hotspot.title.get(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_hotspot_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.closeLabel,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SunsetAmber.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = hotspot.shortMetric.get(language),
                style = MaterialTheme.typography.labelSmall,
                color = SunsetAmber,
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = hotspot.description.get(language),
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = hotspot.engineeringNotes.get(language),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
    }
}
