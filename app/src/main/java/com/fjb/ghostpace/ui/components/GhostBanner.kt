package com.fjb.ghostpace.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fjb.ghostpace.data.model.GhostRank
import com.fjb.ghostpace.ui.theme.DarkSurfaceVariant
import com.fjb.ghostpace.ui.theme.NeonGreen
import com.fjb.ghostpace.ui.theme.NeonMagenta
import com.fjb.ghostpace.ui.theme.TextPrimary
import com.fjb.ghostpace.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun GhostBanner(
    modifier: Modifier = Modifier,
    hasGhostTrack: Boolean,
    ghostDeltaMeters: Float,
    ghostTitle: String? = null,
    ghostRank: GhostRank? = null
) {
    AnimatedVisibility(
        visible = hasGhostTrack,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val isAhead = ghostDeltaMeters >= 0
        val deltaInt = abs(ghostDeltaMeters.toInt())
        val accentColor = if (isAhead) (ghostRank?.color ?: NeonGreen) else NeonMagenta
        val statusText = if (isAhead) {
            "+$deltaInt m por delante de tu Fantasma"
        } else {
            "-$deltaInt m por detrás de tu Fantasma"
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DarkSurfaceVariant)
                .border(1.5.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isAhead) Icons.Default.EmojiEvents else Icons.Default.ElectricBolt,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isAhead) "¡VAS GANANDO EL DUELO!" else "¡APRIETA EL PASO!",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = statusText,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!ghostTitle.isNullOrEmpty()) {
                        Text(
                            text = "Récord a batir en: $ghostTitle",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
