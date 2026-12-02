package com.rgbintegral.vibecli.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rgbintegral.vibecli.R
import com.rgbintegral.vibecli.data.CommandPlan
import com.rgbintegral.vibecli.shizuku.ShizukuState
import com.rgbintegral.vibecli.ui.theme.MonoMd
import com.rgbintegral.vibecli.ui.theme.MonoSm
import com.rgbintegral.vibecli.ui.theme.OnPrimary
import com.rgbintegral.vibecli.ui.theme.OnPrimaryContainer
import com.rgbintegral.vibecli.ui.theme.OnSurface
import com.rgbintegral.vibecli.ui.theme.Outline
import com.rgbintegral.vibecli.ui.theme.OutlineVariant
import com.rgbintegral.vibecli.ui.theme.Primary
import com.rgbintegral.vibecli.ui.theme.SurfaceContainer
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerHigh
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerLow

/**
 * Tarjeta de confirmación del comando interpretado: comando exacto en mono,
 * explicación en español, estado de Shizuku y riesgo, y las acciones
 * Ejecutar / Cancelar con verbos en infinitivo.
 */
@Composable
fun ConfirmationCard(
    plan: CommandPlan,
    shizukuState: ShizukuState,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fullCommand = (listOf(plan.comando) + plan.argumentos).joinToString(" ")
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, Outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.confirm_titulo),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceContainerLow, RoundedCornerShape(8.dp))
                    .border(1.dp, OutlineVariant, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = fullCommand,
                    style = MonoMd,
                    color = OnSurface
                )
            }

            if (plan.argumentos.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    plan.argumentos.forEach { argumento ->
                        Box(
                            modifier = Modifier
                                .background(SurfaceContainerHigh, RoundedCornerShape(6.dp))
                                .border(1.dp, Outline, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = argumento,
                                style = MonoSm,
                                color = OnPrimaryContainer
                            )
                        }
                    }
                }
            }

            Text(
                text = plan.explicacion,
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShizukuIndicator(shizukuState)
                RiskBadge(plan.nivelRiesgo)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceContainerHigh,
                        contentColor = OnSurface
                    ),
                    border = BorderStroke(1.dp, Outline),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.confirm_cancelar),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary,
                        contentColor = OnPrimary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.confirm_ejecutar),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
