package com.rgbintegral.vibecli.ui.console

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rgbintegral.vibecli.R
import com.rgbintegral.vibecli.cognitive.LlmSettings
import com.rgbintegral.vibecli.ui.components.ConfirmationCard
import com.rgbintegral.vibecli.ui.components.LogAccordion
import com.rgbintegral.vibecli.ui.components.PoweredBySeal
import com.rgbintegral.vibecli.ui.components.ShizukuIndicator
import com.rgbintegral.vibecli.ui.theme.OnPrimary
import com.rgbintegral.vibecli.ui.theme.OnSurfaceMuted
import com.rgbintegral.vibecli.ui.theme.OnSurfaceVariant
import com.rgbintegral.vibecli.ui.theme.Outline
import com.rgbintegral.vibecli.ui.theme.OutlineVariant
import com.rgbintegral.vibecli.ui.theme.Primary
import com.rgbintegral.vibecli.ui.theme.PrimaryAccent
import com.rgbintegral.vibecli.ui.theme.StatusDanger
import com.rgbintegral.vibecli.ui.theme.SurfaceContainer
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerLow

/**
 * Consola: entrada en lenguaje natural, confirmación del comando interpretado,
 * resumen y salida cruda de la ejecución en Termux, más los ajustes del modelo.
 */
@Composable
fun ConsoleScreen(viewModel: ConsoleViewModel, modifier: Modifier = Modifier) {
    val shizukuState by viewModel.shizukuState.collectAsStateWithLifecycle()
    val plan by viewModel.plan.collectAsStateWithLifecycle()
    val execution by viewModel.execution.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val isPlanning by viewModel.isPlanning.collectAsStateWithLifecycle()
    val isExecuting by viewModel.isExecuting.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val llmSettings by viewModel.llmSettings.collectAsStateWithLifecycle()

    var instruccion by rememberSaveable { mutableStateOf("") }
    var ajustesExpanded by rememberSaveable { mutableStateOf(false) }
    var baseUrl by remember(llmSettings) { mutableStateOf(llmSettings.baseUrl) }
    var apiKey by remember(llmSettings) { mutableStateOf(llmSettings.apiKey) }
    var modelo by remember(llmSettings) { mutableStateOf(llmSettings.model) }
    val ajustesRotation by animateFloatAsState(
        targetValue = if (ajustesExpanded) 180f else 0f,
        animationSpec = tween(200),
        label = "rotacion-ajustes"
    )

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PrimaryAccent,
        unfocusedBorderColor = OutlineVariant,
        focusedContainerColor = SurfaceContainerLow,
        unfocusedContainerColor = SurfaceContainerLow,
        cursorColor = PrimaryAccent,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedPlaceholderColor = OnSurfaceMuted,
        unfocusedPlaceholderColor = OnSurfaceMuted,
        focusedLabelColor = OnSurfaceVariant,
        unfocusedLabelColor = OnSurfaceVariant
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(SurfaceContainer, RoundedCornerShape(8.dp))
                    .border(1.dp, Outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "R",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrimaryAccent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceMuted
                )
            }
            ShizukuIndicator(shizukuState)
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
                Text(
                    text = stringResource(R.string.console_entrada_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurfaceVariant
                )
                OutlinedTextField(
                    value = instruccion,
                    onValueChange = { instruccion = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.console_entrada_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(8.dp)
                )
                Button(
                    onClick = { viewModel.planCommand(instruccion) },
                    enabled = instruccion.isNotBlank() && !isPlanning && !isExecuting,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary,
                        contentColor = OnPrimary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.console_interpretar),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (isPlanning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = PrimaryAccent
                        )
                        Text(
                            text = stringResource(R.string.console_interpretando),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
        }

        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = StatusDanger
            )
        }

        plan?.let {
            ConfirmationCard(
                plan = it,
                shizukuState = shizukuState,
                onConfirm = { viewModel.confirmAndExecute() },
                onCancel = { viewModel.cancelPlan() }
            )
        }

        if (isExecuting) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = PrimaryAccent
                )
                Text(
                    text = stringResource(R.string.console_ejecutando),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }

        summary?.let {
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
                        text = stringResource(R.string.console_resumen),
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurfaceVariant
                    )
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        execution?.let {
            LogAccordion(
                title = stringResource(R.string.console_salida_cruda),
                stdout = it.stdout,
                stderr = it.stderr,
                exitCode = it.exitCode
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
            border = BorderStroke(1.dp, Outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { ajustesExpanded = !ajustesExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.console_ajustes_modelo),
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.rotate(ajustesRotation)
                    )
                }
                AnimatedVisibility(
                    visible = ajustesExpanded,
                    enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(200)),
                    exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(200))
                ) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.console_base_url)) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(8.dp)
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.console_api_key)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(8.dp)
                        )
                        OutlinedTextField(
                            value = modelo,
                            onValueChange = { modelo = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.console_modelo)) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(8.dp)
                        )
                        Button(
                            onClick = {
                                viewModel.saveLlmSettings(
                                    LlmSettings(
                                        baseUrl = baseUrl,
                                        apiKey = apiKey,
                                        model = modelo,
                                        connectTimeoutSeconds = llmSettings.connectTimeoutSeconds,
                                        readTimeoutSeconds = llmSettings.readTimeoutSeconds
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary,
                                contentColor = OnPrimary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.console_guardar),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        PoweredBySeal()
    }
}
