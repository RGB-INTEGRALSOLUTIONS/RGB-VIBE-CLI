package com.rgbintegral.vibecli.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import com.rgbintegral.vibecli.data.RiskLevel
import com.rgbintegral.vibecli.data.ToolDefinition
import com.rgbintegral.vibecli.ui.components.PoweredBySeal
import com.rgbintegral.vibecli.ui.components.RiskBadge
import com.rgbintegral.vibecli.ui.theme.MonoSm
import com.rgbintegral.vibecli.ui.theme.OnPrimary
import com.rgbintegral.vibecli.ui.theme.OnPrimaryContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusActiveContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusDangerContainer
import com.rgbintegral.vibecli.ui.theme.OnStatusNetworkContainer
import com.rgbintegral.vibecli.ui.theme.OnSurfaceVariant
import com.rgbintegral.vibecli.ui.theme.Outline
import com.rgbintegral.vibecli.ui.theme.OutlineVariant
import com.rgbintegral.vibecli.ui.theme.Primary
import com.rgbintegral.vibecli.ui.theme.PrimaryAccent
import com.rgbintegral.vibecli.ui.theme.StatusActive
import com.rgbintegral.vibecli.ui.theme.StatusActiveContainer
import com.rgbintegral.vibecli.ui.theme.StatusDanger
import com.rgbintegral.vibecli.ui.theme.StatusDangerContainer
import com.rgbintegral.vibecli.ui.theme.StatusNetwork
import com.rgbintegral.vibecli.ui.theme.StatusNetworkContainer
import com.rgbintegral.vibecli.ui.theme.SurfaceContainer
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerHigh
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerLow

/**
 * Herramientas CLI: registro activo de herramientas y editor del esquema JSON
 * del catálogo.
 */
@Composable
fun ToolsScreen(viewModel: ToolsViewModel, modifier: Modifier = Modifier) {
    val tools by viewModel.tools.collectAsStateWithLifecycle()
    val jsonText by viewModel.jsonText.collectAsStateWithLifecycle()
    val validationErrors by viewModel.validationErrors.collectAsStateWithLifecycle()
    val lastApplied by viewModel.lastApplied.collectAsStateWithLifecycle()
    var selectedToolId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.tools_titulo),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = stringResource(R.string.tools_descripcion),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant
        )

        HorizontalDivider(color = OutlineVariant)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.tools_registro_activo, tools.size),
                style = MaterialTheme.typography.titleSmall,
                color = OnSurfaceVariant
            )
            Text(
                text = stringResource(R.string.tools_toca_editar),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }

        tools.forEach { tool ->
            ToolCard(
                tool = tool,
                selected = selectedToolId == tool.id,
                onSelect = {
                    selectedToolId = if (selectedToolId == tool.id) null else tool.id
                },
                onDelete = { viewModel.deleteTool(tool.id) }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.tools_esquema_json),
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurfaceVariant
                    )
                    JsonStatusBadge(
                        hasErrors = validationErrors.isNotEmpty(),
                        applied = lastApplied
                    )
                }
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { viewModel.updateJson(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    minLines = 12,
                    textStyle = MonoSm.copy(color = MaterialTheme.colorScheme.onSurface),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryAccent,
                        unfocusedBorderColor = OutlineVariant,
                        focusedContainerColor = SurfaceContainerLow,
                        unfocusedContainerColor = SurfaceContainerLow,
                        cursorColor = PrimaryAccent,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.restoreDefaults() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, Outline),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tools_restaurar),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Button(
                        onClick = { viewModel.applyJson() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = OnPrimary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tools_validar),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                validationErrors.forEach { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger
                    )
                }
                if (lastApplied && validationErrors.isEmpty()) {
                    Text(
                        text = stringResource(R.string.tools_aplicado),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusActive
                    )
                }
            }
        }

        PoweredBySeal()
    }
}

@Composable
private fun ToolCard(
    tool: ToolDefinition,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, if (selected) PrimaryAccent else Outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tool.nombre,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .background(SurfaceContainerHigh, RoundedCornerShape(6.dp))
                        .border(1.dp, Outline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = tool.comando,
                        style = MonoSm,
                        color = OnPrimaryContainer
                    )
                }
                ShizukuToolBadge(tool)
            }

            Text(
                text = tool.descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RiskBadge(tool.nivelRiesgo)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tool.ejemplos.forEach { ejemplo ->
                        Box(
                            modifier = Modifier
                                .background(SurfaceContainerLow, RoundedCornerShape(6.dp))
                                .border(1.dp, OutlineVariant, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = ejemplo,
                                style = MonoSm,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.tools_modo_no_interactivo),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
                tool.argumentosPorDefecto.firstOrNull()?.let { argumento ->
                    Box(
                        modifier = Modifier
                            .background(SurfaceContainerLow, RoundedCornerShape(6.dp))
                            .border(1.dp, OutlineVariant, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = argumento,
                            style = MonoSm,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.tools_eliminar),
                        tint = StatusDanger
                    )
                }
            }
        }
    }
}

/**
 * Insignia de Shizuku por herramienta, como en el prototipo: la etiqueta
 * depende de si la herramienta requiere Shizuku y de su nivel de riesgo.
 */
@Composable
private fun ShizukuToolBadge(tool: ToolDefinition) {
    val (containerColor, textColor, dotColor, label) = when {
        tool.requiereShizuku -> ShizukuToolBadgeColors(
            StatusDangerContainer, OnStatusDangerContainer, StatusDanger, "SHIZUKU: REQUERIDO"
        )
        tool.nivelRiesgo == RiskLevel.RED -> ShizukuToolBadgeColors(
            StatusNetworkContainer, OnStatusNetworkContainer, StatusNetwork, "SHIZUKU: PERMITIDO"
        )
        else -> ShizukuToolBadgeColors(
            StatusActiveContainer, OnStatusActiveContainer, StatusActive, "SIN ELEVACIÓN"
        )
    }
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .background(containerColor, shape)
            .border(1.dp, dotColor.copy(alpha = 0.3f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

private data class ShizukuToolBadgeColors(
    val container: Color,
    val text: Color,
    val dot: Color,
    val label: String
)

@Composable
private fun JsonStatusBadge(hasErrors: Boolean, applied: Boolean) {
    val (containerColor, textColor, dotColor, label) = when {
        hasErrors -> ShizukuToolBadgeColors(
            StatusDangerContainer,
            OnStatusDangerContainer,
            StatusDanger,
            stringResource(R.string.tools_json_invalido)
        )
        applied -> ShizukuToolBadgeColors(
            StatusActiveContainer,
            OnStatusActiveContainer,
            StatusActive,
            stringResource(R.string.tools_json_valido)
        )
        else -> ShizukuToolBadgeColors(
            SurfaceContainerHigh,
            OnSurfaceVariant,
            OnSurfaceVariant,
            stringResource(R.string.tools_json_sin_validar)
        )
    }
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .background(containerColor, shape)
            .border(1.dp, dotColor.copy(alpha = 0.3f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
