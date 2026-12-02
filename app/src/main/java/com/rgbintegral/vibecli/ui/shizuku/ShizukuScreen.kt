package com.rgbintegral.vibecli.ui.shizuku

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rgbintegral.vibecli.R
import com.rgbintegral.vibecli.shizuku.ShizukuState
import com.rgbintegral.vibecli.shizuku.ShizukuStatus
import com.rgbintegral.vibecli.ui.components.PoweredBySeal
import com.rgbintegral.vibecli.ui.components.ShizukuIndicator
import com.rgbintegral.vibecli.ui.theme.MonoSm
import com.rgbintegral.vibecli.ui.theme.OnPrimary
import com.rgbintegral.vibecli.ui.theme.OnStatusWarningContainer
import com.rgbintegral.vibecli.ui.theme.OnSurfaceVariant
import com.rgbintegral.vibecli.ui.theme.Outline
import com.rgbintegral.vibecli.ui.theme.OutlineVariant
import com.rgbintegral.vibecli.ui.theme.Primary
import com.rgbintegral.vibecli.ui.theme.StatusActive
import com.rgbintegral.vibecli.ui.theme.StatusDanger
import com.rgbintegral.vibecli.ui.theme.StatusDangerContainer
import com.rgbintegral.vibecli.ui.theme.StatusWarning
import com.rgbintegral.vibecli.ui.theme.StatusWarningContainer
import com.rgbintegral.vibecli.ui.theme.SurfaceContainer
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerHigh
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerLow

/**
 * Diagnóstico Shizuku: estado del servicio, desglose del binder y del permiso,
 * acciones de solicitud y reintento, y explicación de cómo funciona.
 */
@Composable
fun ShizukuScreen(viewModel: ShizukuViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var dismissed by rememberSaveable { mutableStateOf(false) }
    val status = state.status

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.shizuku_titulo),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = stringResource(R.string.shizuku_diagnostico_ipc),
                style = MonoSm,
                color = OnSurfaceVariant
            )
        }

        HorizontalDivider(color = OutlineVariant)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
            border = BorderStroke(1.dp, Outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShizukuIndicator(state)

                Text(
                    text = statusWord(status),
                    style = MaterialTheme.typography.headlineLarge,
                    color = statusColor(status)
                )
                Text(
                    text = statusExplanation(status),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )

                state.lastError?.toString()?.takeIf { it.isNotBlank() }?.let { lastError ->
                    Text(
                        text = "Último error: $lastError",
                        style = MonoSm,
                        color = StatusDanger
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceContainerLow, RoundedCornerShape(8.dp))
                        .border(1.dp, OutlineVariant, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiagnosticRow(
                            label = stringResource(R.string.shizuku_instalado),
                            value = if (state.installed) "Detectado" else "No detectado",
                            valueColor = if (state.installed) StatusActive else StatusDanger
                        )
                        HorizontalDivider(color = OutlineVariant)
                        DiagnosticRow(
                            label = stringResource(R.string.shizuku_binder),
                            value = if (state.binderAlive) "Activo" else "Inactivo",
                            valueColor = if (state.binderAlive) StatusActive else StatusWarning
                        )
                        HorizontalDivider(color = OutlineVariant)
                        DiagnosticRow(
                            label = stringResource(R.string.shizuku_permiso),
                            value = when {
                                state.permissionGranted -> "Concedido"
                                state.permissionPermanentlyDenied -> "Bloqueado"
                                else -> "Pendiente"
                            },
                            valueColor = when {
                                state.permissionGranted -> StatusActive
                                else -> StatusDanger
                            }
                        )
                    }
                }
            }
        }

        if (status != ShizukuStatus.READY && !dismissed) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = StatusWarningContainer),
                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.shizuku_sin_privilegiados),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnStatusWarningContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Button(
            onClick = { viewModel.requestPermission() },
            enabled = status == ShizukuStatus.NO_PERMISSION,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Primary,
                contentColor = OnPrimary
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = stringResource(R.string.shizuku_solicitar),
                style = MaterialTheme.typography.labelLarge
            )
        }

        Button(
            onClick = { viewModel.retry() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, Outline),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = stringResource(R.string.shizuku_reintentar),
                style = MaterialTheme.typography.labelLarge
            )
        }

        TextButton(
            onClick = { dismissed = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.shizuku_continuar),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
            border = BorderStroke(1.dp, Outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.shizuku_como_funciona),
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.shizuku_como_funciona_texto),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
            }
        }

        PoweredBySeal()
    }
}

private fun statusWord(status: ShizukuStatus): String = when (status) {
    ShizukuStatus.READY -> "ACTIVO"
    ShizukuStatus.NOT_RUNNING -> "INACTIVO"
    ShizukuStatus.NOT_INSTALLED -> "NO DISPONIBLE"
    ShizukuStatus.NO_PERMISSION -> "SIN PERMISO"
    ShizukuStatus.PERMISSION_DENIED_PERMANENTLY -> "PERMISO BLOQUEADO"
}

private fun statusColor(status: ShizukuStatus): Color = when (status) {
    ShizukuStatus.READY -> StatusActive
    ShizukuStatus.NOT_RUNNING -> StatusWarning
    ShizukuStatus.NOT_INSTALLED -> StatusDanger
    ShizukuStatus.NO_PERMISSION -> StatusWarning
    ShizukuStatus.PERMISSION_DENIED_PERMANENTLY -> StatusDanger
}

private fun statusExplanation(status: ShizukuStatus): String = when (status) {
    ShizukuStatus.READY ->
        "Shizuku está instalado, el binder está activo y el permiso está concedido. Los comandos privilegiados pueden ejecutarse."
    ShizukuStatus.NOT_RUNNING ->
        "El puente Binder está inactivo o el permiso para RGB VIBE CLI aún está pendiente de autorización. Inicia el servicio de Shizuku o concede el acceso para ejecutar este comando."
    ShizukuStatus.NOT_INSTALLED ->
        "Shizuku no está instalado en este dispositivo. Instálalo y ábrelo una vez para habilitar los comandos privilegiados."
    ShizukuStatus.NO_PERMISSION ->
        "Shizuku está en ejecución, pero RGB VIBE CLI aún no tiene permiso. Solicítalo para habilitar los comandos privilegiados."
    ShizukuStatus.PERMISSION_DENIED_PERMANENTLY ->
        "El permiso fue denegado de forma permanente. Revócalo y vuelve a concederlo desde la app de Shizuku."
}

@Composable
private fun DiagnosticRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(valueColor, CircleShape)
            )
            Text(
                text = value,
                style = MonoSm,
                color = valueColor
            )
        }
    }
}
