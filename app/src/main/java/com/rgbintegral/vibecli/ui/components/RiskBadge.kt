package com.rgbintegral.vibecli.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rgbintegral.vibecli.data.RiskLevel
import com.rgbintegral.vibecli.ui.theme.OnStatusActiveContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusDangerContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusNetworkContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusWarningContainer
import com.rgbintegral.vibecli.ui.theme.StatusActive
import com.rgbintegral.vibecli.ui.theme.StatusActiveContainer
import com.rgbintegral.vibecli.ui.theme.StatusDanger
import com.rgbintegral.vibecli.ui.theme.StatusDangerContainer
import com.rgbintegral.vibecli.ui.theme.StatusNetwork
import com.rgbintegral.vibecli.ui.theme.StatusNetworkContainer
import com.rgbintegral.vibecli.ui.theme.StatusWarning
import com.rgbintegral.vibecli.ui.theme.StatusWarningContainer

/**
 * Píldora de riesgo en mayúsculas (11sp semibold, radio 6dp como en los
 * prototipos). Color semántico por nivel: LECTURA esmeralda, RED azul de red,
 * ESCRITURA ámbar, PRIVILEGIADO rojo.
 */
@Composable
fun RiskBadge(nivel: RiskLevel, modifier: Modifier = Modifier) {
    val (containerColor, textColor, dotColor, label) = when (nivel) {
        RiskLevel.LECTURA -> Quadruple(
            StatusActiveContainer, OnStatusActiveContainer, StatusActive, "LECTURA"
        )
        RiskLevel.RED -> Quadruple(
            StatusNetworkContainer, OnStatusNetworkContainer, StatusNetwork, "RED"
        )
        RiskLevel.ESCRITURA -> Quadruple(
            StatusWarningContainer, OnStatusWarningContainer, StatusWarning, "ESCRITURA"
        )
        RiskLevel.PRIVILEGIADO -> Quadruple(
            StatusDangerContainer, OnStatusDangerContainer, StatusDanger, "PRIVILEGIADO / SHIZUKU"
        )
    }
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .background(containerColor, shape)
            .border(1.dp, dotColor.copy(alpha = 0.3f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = label,
                color = textColor,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

private data class Quadruple(
    val container: androidx.compose.ui.graphics.Color,
    val text: androidx.compose.ui.graphics.Color,
    val dot: androidx.compose.ui.graphics.Color,
    val label: String
)
