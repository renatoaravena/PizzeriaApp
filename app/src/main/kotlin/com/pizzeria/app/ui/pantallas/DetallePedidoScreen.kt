package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.BotonCancelar
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.DialogoCancelar
import com.pizzeria.app.ui.componentes.DialogoConfirmar
import com.pizzeria.app.ui.componentes.EtiquetaEstado
import com.pizzeria.app.ui.componentes.EventoHistorial
import com.pizzeria.app.ui.componentes.FilaDato
import com.pizzeria.app.ui.componentes.MensajeVacio
import com.pizzeria.app.ui.componentes.PreferenciasEntrega
import com.pizzeria.app.ui.componentes.ProgresoEntrega
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.viewmodel.ActividadUi
import com.pizzeria.app.viewmodel.PedidoUi
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.MAX_NOTA
import com.pizzeria.utils.formatearHora
import java.time.LocalTime

@Composable
fun DetallePedidoScreen(
    pedidoId: Int,
    pedido: PedidoUi?,
    historial: List<ActividadUi>,
    cargando: Boolean,
    onAvanzar: () -> Unit,
    onCancelar: () -> Unit,
    onEliminar: () -> Unit,
    onActualizar: (notas: String, tipo: TipoEntrega, horario: LocalTime?, indicaciones: String) -> Unit,
    onAgregarNota: (String) -> Unit,
    onEditarNota: (Int, String) -> Unit,
    onEliminarNota: (Int) -> Unit,
    onCompartir: (String) -> Unit,
    onLlamar: (String) -> Unit
) {
    if (pedido == null) {
        MensajeVacio("No se encontró el pedido N°$pedidoId. Puede que haya sido eliminado o que el enlace no sea válido.")
        return
    }
    var confirmarCancelacion by rememberSaveable { mutableStateOf(false) }
    var confirmarEliminacion by rememberSaveable { mutableStateOf(false) }
    var editando by rememberSaveable { mutableStateOf(false) }
    // null = sin diálogo; -1 = nota nueva; otro = id de la nota que se edita
    var notaEnEdicion by rememberSaveable { mutableStateOf<Int?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pedido.cliente,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            EtiquetaEstado(pedido.estado)
        }
        Text("Fecha: ${pedido.fecha}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(pedido.entrega)
        pedido.indicaciones?.let { Text("Indicaciones: $it", style = MaterialTheme.typography.bodyMedium) }
        pedido.preferenciasCliente?.let {
            Text("Preferencias del cliente: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        pedido.repartidor?.let { Text("Repartidor: $it") }
        AnimatedVisibility(
            pedido.progreso != null,
            enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
            exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
        ) {
            ProgresoEntrega(pedido.progreso ?: 1f, Modifier.padding(top = 8.dp))
        }

        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                TituloSeccion("Productos")
                pedido.lineas.forEach { linea ->
                    Row {
                        Text(linea.descripcion, Modifier.weight(1f))
                        Text(linea.precio)
                    }
                    Text(
                        linea.ingredientes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                FilaDato("Subtotal", pedido.subtotal)
                pedido.descuentos?.let { FilaDato("Descuentos", it) }
                FilaDato("IVA (19%)", pedido.iva)
                FilaDato("Total", pedido.total, destacado = true)
            }
        }
        Text(
            "Notas: ${pedido.notas ?: "sin notas"}",
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(16.dp))
        if (pedido.accion != null || pedido.puedeCancelar) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pedido.accion?.let { texto ->
                    Button(onClick = onAvanzar, enabled = !cargando, modifier = Modifier.weight(1f)) { Text(texto) }
                }
                if (pedido.puedeCancelar) {
                    BotonCancelar(enabled = !cargando, onClick = { confirmarCancelacion = true }, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (pedido.puedeEditar) {
                BotonSecundario("Editar", Icons.Filled.Edit, { editando = true }, Modifier.weight(1f))
            }
            if (pedido.puedeEliminar) {
                BotonSecundario("Eliminar", Icons.Filled.Delete, { confirmarEliminacion = true }, Modifier.weight(1f))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonSecundario("Compartir", Icons.Filled.Share, { onCompartir(pedido.textoCompartir) }, Modifier.weight(1f))
            BotonSecundario("Llamar", Icons.Filled.Call, { onLlamar(pedido.telefono) }, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TituloSeccion("Historial (${historial.size})", Modifier.weight(1f))
            TextButton(onClick = { notaEnEdicion = NOTA_NUEVA }, enabled = !cargando) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Agregar nota")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("historial")) {
            historial.forEach { evento ->
                EventoHistorial(evento) {
                    if (evento.editable) {
                        IconButton(onClick = { notaEnEdicion = evento.id }, enabled = !cargando) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar nota")
                        }
                        IconButton(onClick = { onEliminarNota(evento.id) }, enabled = !cargando) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar nota")
                        }
                    }
                }
            }
        }
    }

    if (confirmarCancelacion) {
        DialogoCancelar(
            pedidoId = pedido.id,
            onConfirmar = {
                onCancelar()
                confirmarCancelacion = false
            },
            onDescartar = { confirmarCancelacion = false }
        )
    }
    if (confirmarEliminacion) {
        DialogoConfirmar(
            titulo = "Eliminar pedido N°${pedido.id}",
            texto = "El pedido desaparece de la lista. Su historial se conserva en el registro de eventos.",
            confirmar = "Eliminar",
            onConfirmar = {
                onEliminar()
                confirmarEliminacion = false
            },
            onDescartar = { confirmarEliminacion = false }
        )
    }
    if (editando) {
        DialogoEditarPedido(pedido, onDescartar = { editando = false }) { notas, tipo, horario, indicaciones ->
            onActualizar(notas, tipo, horario, indicaciones)
            editando = false
        }
    }
    notaEnEdicion?.let { id ->
        val inicial = historial.find { it.id == id }?.descripcion.orEmpty()
        DialogoNota(inicial, esNueva = id == NOTA_NUEVA, onDescartar = { notaEnEdicion = null }) { texto ->
            if (id == NOTA_NUEVA) onAgregarNota(texto) else onEditarNota(id, texto)
            notaEnEdicion = null
        }
    }
}

private const val NOTA_NUEVA = -1

@Composable
private fun DialogoEditarPedido(
    pedido: PedidoUi,
    onDescartar: () -> Unit,
    onGuardar: (String, TipoEntrega, LocalTime?, String) -> Unit
) {
    var notas by rememberSaveable { mutableStateOf(pedido.notas.orEmpty()) }
    var tipo by rememberSaveable { mutableStateOf(pedido.tipoEntrega) }
    var horario by rememberSaveable { mutableStateOf(pedido.horario?.let(::formatearHora)) }
    var indicaciones by rememberSaveable { mutableStateOf(pedido.indicaciones.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDescartar,
        title = { Text("Editar pedido N°${pedido.id}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text("Notas") },
                    supportingText = { Text("${notas.length}/$MAX_NOTA") },
                    isError = notas.length > MAX_NOTA,
                    modifier = Modifier.fillMaxWidth()
                )
                PreferenciasEntrega(
                    tipo = tipo,
                    permiteDomicilio = pedido.clienteConDireccion,
                    horario = horario?.let(LocalTime::parse),
                    indicaciones = indicaciones,
                    error = null,
                    onTipo = { tipo = it },
                    onHorario = { horario = it?.let(::formatearHora) },
                    onIndicaciones = { indicaciones = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(notas, tipo, horario?.let(LocalTime::parse), indicaciones) }, enabled = notas.length <= MAX_NOTA) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDescartar) { Text("Volver") } }
    )
}

@Composable
private fun DialogoNota(inicial: String, esNueva: Boolean, onDescartar: () -> Unit, onGuardar: (String) -> Unit) {
    var texto by rememberSaveable { mutableStateOf(inicial) }
    val valido = texto.isNotBlank() && texto.length <= MAX_NOTA
    AlertDialog(
        onDismissRequest = onDescartar,
        title = { Text(if (esNueva) "Nueva nota" else "Editar nota") },
        text = {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("Nota para el historial") },
                supportingText = { Text("${texto.length}/$MAX_NOTA") },
                isError = texto.length > MAX_NOTA,
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("textoNota")
            )
        },
        confirmButton = { TextButton(onClick = { onGuardar(texto) }, enabled = valido) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDescartar) { Text("Volver") } }
    )
}

@Composable
private fun BotonSecundario(texto: String, icono: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(texto)
    }
}
