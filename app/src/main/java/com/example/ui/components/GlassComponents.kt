package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AngkorBlack
import com.example.ui.theme.AngkorBlue
import com.example.ui.theme.AngkorBlueContainer
import com.example.ui.theme.AngkorEmerald
import com.example.ui.theme.AngkorGlassElevated
import com.example.ui.theme.AngkorGlassStroke
import com.example.ui.theme.AngkorGlassSurface
import com.example.ui.theme.AngkorRed
import com.example.ui.theme.AngkorRedGlow
import com.example.ui.theme.AngkorTextSecondary
import com.example.ui.theme.AngkorWhite

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color? = null,
    borderColor: Color = AngkorGlassStroke,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (glowColor != null) {
        modifier
            .fillMaxWidth()
            .shadow(elevation = 14.dp, shape = MaterialTheme.shapes.large, ambientColor = glowColor, spotColor = glowColor)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.large,
        color = AngkorGlassSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            AngkorGlassElevated.copy(alpha = 0.65f),
                            AngkorGlassSurface.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun NeonActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentBrush: Brush = Brush.horizontalGradient(listOf(AngkorRed, AngkorBlue)),
    testTag: String = "neon_button"
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = AngkorRedGlow, spotColor = AngkorRedGlow)
            .clip(RoundedCornerShape(18.dp))
            .background(accentBrush)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = AngkorWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IosSettingRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = "ios_switch"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = AngkorWhite
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AngkorTextSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AngkorWhite,
                checkedTrackColor = AngkorEmerald,
                uncheckedThumbColor = AngkorWhite,
                uncheckedTrackColor = AngkorGlassElevated,
                uncheckedBorderColor = AngkorGlassStroke
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun <T> GlassChipRow(
    items: List<T>,
    selectedItem: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "glass_chip"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEachIndexed { idx, item ->
            val selected = item == selectedItem
            val bg by animateColorAsState(
                targetValue = if (selected) AngkorBlueContainer else AngkorBlack.copy(alpha = 0.7f),
                label = "chip_bg"
            )
            val border = if (selected) AngkorBlue else AngkorGlassStroke
            val textColor = if (selected) AngkorWhite else AngkorTextSecondary

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(1.dp, border, RoundedCornerShape(14.dp))
                    .clickable { onSelect(item) }
                    .testTag("${testTagPrefix}_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelFor(item),
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}
