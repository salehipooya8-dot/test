
package com.pouya.povia.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pouya.povia.data.AssistantState
import com.pouya.povia.ui.theme.PoviaColors

@Composable
fun PoviaCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = PoviaColors.Surface,
        border = BorderStroke(
            1.dp,
            PoviaColors.Mint.copy(alpha = 0.12f)
        )
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        color = PoviaColors.Mint,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
fun StatusPill(state: AssistantState) {
    val (label, color) = when (state) {
        AssistantState.READY -> "آماده" to PoviaColors.Mint
        AssistantState.LISTENING -> "در حال شنیدن…" to PoviaColors.Warn
        AssistantState.PROCESSING -> "در حال پردازش…" to PoviaColors.MintDeep
        AssistantState.EXECUTING -> "در حال اجرا…" to PoviaColors.MintDeep
    }

    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun MicButton(state: AssistantState, onClick: () -> Unit) {
    val listening = state == AssistantState.LISTENING

    val transition = rememberInfiniteTransition(label = "povia_mic")

    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (listening) 1.12f else 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (listening) 700 else 2200,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val glow by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = if (listening) 0.75f else 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = Modifier.size(156.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = this.center
            val radius = size.minDimension / 2f

            drawCircle(
                color = PoviaColors.Mint.copy(alpha = glow * 0.18f),
                radius = radius * pulse
            )

            drawCircle(
                color = PoviaColors.Mint.copy(alpha = glow),
                radius = radius * 0.77f,
                style = Stroke(width = 2.dp.toPx())
            )

            drawCircle(
                color = PoviaColors.Mint.copy(alpha = 0.12f),
                radius = radius * 0.65f,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .size(100.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        if (listening) {
                            listOf(
                                Color(0xFFFFC078),
                                Color(0xFFD66C28)
                            )
                        } else {
                            listOf(
                                Color(0xFF80FFD0),
                                Color(0xFF159D70),
                                Color(0xFF07543C)
                            )
                        }
                    )
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (listening) {
                    Icons.Default.Stop
                } else {
                    Icons.Default.Mic
                },
                contentDescription = if (listening) "توقف" else "شروع شنیدن",
                tint = Color(0xFF03150E),
                modifier = Modifier.size(43.dp)
            )
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = PoviaColors.Text,
                fontWeight = FontWeight.SemiBold
            )

            if (subtitle != null) {
                Text(
                    subtitle,
                    color = PoviaColors.TextDim,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PoviaColors.Bg,
                checkedTrackColor = PoviaColors.Mint,
                uncheckedThumbColor = PoviaColors.TextDim,
                uncheckedTrackColor = PoviaColors.SurfaceHigh
            )
        )
    }
}
