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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.rgbintegral.vibecli.shizuku.ShizukuState
import com.rgbintegral.vibecli.shizuku.ShizukuStatus
import com.rgbintegral.vibecli.ui.theme.OnStatusActiveContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusDangerContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusWarningContainer
import com.rgbintegral.vibecli.ui.theme.StatusActive
import com.rgbintegral.vibecli.ui.theme.StatusActiveContainer
import com.rgbintegral.vibecli.ui.theme.StatusDanger
import com.rgbintegral.vibecli.ui.theme.StatusDangerContainer
import com.rgbintegral.vibecli.ui.theme.StatusWarning
import com.rgbintegral.vibecli.ui.theme.StatusWarningContainer

/**
 * Chip compacto de estado de Shizuku con punto de color y texto en mayúsculas
 * (11sp semibold, píldora de radio completo como en el prototipo de consola).
 */
@Composable
fun ShizukuIndicator(state: ShizukuState, modifier: Modifier = Modifier) {
    val (containerColor, textColor, dotColor, label) = when (state.status) {
        ShizukuStatus.READY -> ShizukuChipColors(
            StatusActiveContainer, OnStatusActiveContainer, StatusActive, "SHIZUKU: ACTIVE"
        )
        ShizukuStatus.NO_PERMISSION -> ShizukuChipColors(
            StatusWarningContainer, OnStatusWarningContainer, StatusWarning, "SHIZUKU: SIN PERMISO"
        )
        ShizukuStatus.NOT_RUNNING -> ShizukuChipColors(
            StatusWarningContainer, OnStatusWarningContainer, StatusWarning, "SHIZUKU: INACTIVE"
        )
        ShizukuStatus.NOT_INSTALLED -> ShizukuChipColors(
            StatusDangerContainer, OnStatusDangerContainer, StatusDanger, "SHIZUKU: NO DISPONIBLE"
        )
        ShizukuStatus.PERMISSION_DENIED_PERMANENTLY -> ShizukuChipColors(
            StatusDangerContainer, OnStatusDangerContainer, StatusDanger, "SHIZUKU: BLOQUEADO"
        )
    }
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .background(containerColor, shape)
            .border(1.dp, dotColor.copy(alpha = 0.3f), shape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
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

private data class ShizukuChipColors(
    val container: Color,
    val text: Color,
    val dot: Color,
    val label: String
)
