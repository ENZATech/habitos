package com.enzatech.habitos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val areaColors = mapOf(
    "Study" to Color(0xFF7C9BE8), "Health" to Color(0xFF4FAE87), "Social" to Color(0xFFE58AA8),
    "Rest" to Color(0xFF5DB5B0), "Fun" to Color(0xFFE9A93B), "Chores" to Color(0xFF9A93D6),
)

@Composable
fun AreaChip(area: String, modifier: Modifier = Modifier) {
    val accent = areaColors[area] ?: MaterialTheme.colorScheme.primary
    val fill = if (MaterialTheme.colorScheme.background == Color(0xFF12151C)) accent.copy(alpha = .22f) else accent.copy(alpha = .18f)
    Text(area, modifier.defaultMinSize(minHeight = 32.dp).background(fill, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
}
