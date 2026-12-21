package com.pizzeria.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.pizzeria.data.logic.ANTICIPACION_MINIMA_MIN
import com.pizzeria.data.logic.AVISO_PREVIO_MIN
import com.pizzeria.data.logic.MAX_INDICACIONES
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.utils.formatearHora
import java.time.LocalTime

// tipo de entrega, horario e indicaciones; se usa al crear y al editar un pedido
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferenciasEntrega(
    tipo: TipoEntrega?,
    permiteDomicilio: Boolean,
    horario: LocalTime?,
    indicaciones: String,
    error: String?,
    onTipo: (TipoEntrega) -> Unit,
    onHorario: (LocalTime?) -> Unit,
    onIndicaciones: (String) -> Unit
) {
    var elegirHora by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TipoEntrega.entries.forEachIndexed { indice, opcion ->
                SegmentedButton(
                    selected = tipo == opcion,
                    onClick = { onTipo(opcion) },
                    enabled = opcion == TipoEntrega.RETIRO || permiteDomicilio,
                    shape = SegmentedButtonDefaults.itemShape(indice, TipoEntrega.entries.size)
                ) { Text(opcion.descripcion) }
            }
        }
        if (!permiteDomicilio) {
            Text(
                "El cliente no tiene dirección registrada: solo puede retirar en el local.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = horario == null, onClick = { onHorario(null) }, label = { Text("Lo antes posible") })
            FilterChip(
                selected = horario != null,
                onClick = { elegirHora = true },
                label = { Text(horario?.let { "Programado ${formatearHora(it)}" } ?: "Programar hora") },
                modifier = Modifier.testTag("programar")
            )
        }
        AnimatedVisibility(horario != null, enter = fadeIn(), exit = fadeOut()) {
            Text(
                "Se enviará un recordatorio $AVISO_PREVIO_MIN minutos antes de la hora.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        OutlinedTextField(
            value = indicaciones,
            onValueChange = onIndicaciones,
            label = { Text("Indicaciones de entrega (opcional)") },
            supportingText = { Text("${indicaciones.length}/$MAX_INDICACIONES") },
            isError = indicaciones.length > MAX_INDICACIONES,
            modifier = Modifier.fillMaxWidth()
        )
        MensajeError(error)
    }

    if (elegirHora) {
        val inicial = horario ?: LocalTime.now().plusMinutes(ANTICIPACION_MINIMA_MIN + 5)
        val estado = rememberTimePickerState(inicial.hour, inicial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { elegirHora = false },
            title = { Text("Hora de entrega") },
            text = { TimePicker(state = estado) },
            confirmButton = {
                TextButton(onClick = {
                    onHorario(LocalTime.of(estado.hour, estado.minute))
                    elegirHora = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { elegirHora = false }) { Text("Volver") } }
        )
    }
}
