package com.enzatech.habitos.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.ui.theme.LocalHabitOSColors

@Composable
fun SoftProgressBar(progress: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier.fillMaxWidth().height(6.dp),
        color = LocalHabitOSColors.current.success, trackColor = LocalHabitOSColors.current.track, strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
}
