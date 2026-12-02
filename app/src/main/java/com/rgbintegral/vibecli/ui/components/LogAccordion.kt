package com.rgbintegral.vibecli.ui.components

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rgbintegral.vibecli.R
import com.rgbintegral.vibecli.ui.theme.MonoSm
import com.rgbintegral.vibecli.ui.theme.OnSurfaceMuted
import com.rgbintegral.vibecli.ui.theme.OnSurfaceVariant
import com.rgbintegral.vibecli.ui.theme.Outline
import com.rgbintegral.vibecli.ui.theme.OutlineVariant
import com.rgbintegral.vibecli.ui.theme.StatusActive
import com.rgbintegral.vibecli.ui.theme.StatusDanger
import com.rgbintegral.vibecli.ui.theme.SurfaceContainer
import com.rgbintegral.vibecli.ui.theme.SurfaceContainerLow

/**
 * Acordeón de salida cruda de consola, colapsado por defecto. La expansión
 * usa la duración de entrada de superficie del diseño (200 ms).
 */
@Composable
fun LogAccordion(
    title: String,
    stdout: String,
    stderr: String,
    exitCode: Int,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "rotacion-expandir"
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, Outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "exit $exitCode",
                    style = MonoSm,
                    color = if (exitCode == 0) StatusActive else StatusDanger
                )
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier.rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(200))
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LogSection(
                        label = stringResource(R.string.log_stdout),
                        text = stdout
                    )
                    LogSection(
                        label = stringResource(R.string.log_stderr),
                        text = stderr
                    )
                }
            }
        }
    }
}

@Composable
private fun LogSection(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = OnSurfaceVariant
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp, max = 240.dp)
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .background(SurfaceContainerLow, RoundedCornerShape(8.dp))
                .border(1.dp, OutlineVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            SelectionContainer {
                Text(
                    text = text.ifBlank { stringResource(R.string.log_sin_salida) },
                    style = MonoSm.copy(
                        color = if (text.isBlank()) OnSurfaceMuted else OnSurfaceVariant
                    )
                )
            }
        }
    }
}
