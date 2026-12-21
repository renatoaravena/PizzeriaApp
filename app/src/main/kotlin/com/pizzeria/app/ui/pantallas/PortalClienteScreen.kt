package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.EtiquetaEstado
import com.pizzeria.app.ui.componentes.EventoHistorial
import com.pizzeria.app.ui.componentes.FiltroChips
import com.pizzeria.app.ui.componentes.MensajeVacio
import com.pizzeria.app.ui.componentes.ProgresoEntrega
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.viewmodel.ClienteUi
import com.pizzeria.app.viewmodel.FiltroHistorial
import com.pizzeria.app.viewmodel.SeguimientoUi

@Composable
fun PortalClienteScreen(
    nombre: String,
    cliente: ClienteUi?,
    promocion: String?,
    activos: List<SeguimientoUi>,
    historial: List<SeguimientoUi>,
    filtro: FiltroHistorial,
    onFiltro: (FiltroHistorial) -> Unit
) {
    var expandido by rememberSaveable { mutableStateOf<Int?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "saludo") {
            Column {
                Saludo("Hola, ${nombre.substringBefore(' ')}")
                cliente?.let {
                    Text(it.direccion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (it.preferencias.isNotBlank()) {
                        Text("Tus preferencias: ${it.preferencias}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item(key = "promocion") {
            AnimatedVisibility(
                promocion != null,
                enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
                exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
            ) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Promoción vigente", fontWeight = FontWeight.SemiBold)
                        Text(promocion.orEmpty())
                    }
                }
            }
        }

        item(key = "tituloActivos") { TituloSeccion("Pedidos en curso (${activos.size})") }
        if (activos.isEmpty()) {
            item(key = "sinActivos") { MensajeVacio("No tienes pedidos en curso.", Modifier.animateItem()) }
        }
        items(activos, key = { "a${it.pedido.id}" }) { seguimiento ->
            TarjetaSeguimiento(
                seguimiento,
                expandido = expandido == seguimiento.pedido.id,
                onExpandir = { expandido = if (expandido == seguimiento.pedido.id) null else seguimiento.pedido.id },
                modifier = Modifier.animateItem(fadeInSpec = tween(DURACION_FUNDIDO), fadeOutSpec = tween(DURACION_FUNDIDO))
            )
        }

        item(key = "tituloHistorial") {
            Column {
                TituloSeccion("Historial de pedidos", Modifier.padding(top = 8.dp))
                FiltroChips(FiltroHistorial.entries.map { it to it.descripcion }, filtro, onFiltro)
            }
        }
        if (historial.isEmpty()) {
            item(key = "sinHistorial") { MensajeVacio("Aún no hay pedidos en esta categoría.", Modifier.animateItem()) }
        }
        items(historial, key = { "h${it.pedido.id}" }) { seguimiento ->
            TarjetaSeguimiento(
                seguimiento,
                expandido = expandido == seguimiento.pedido.id,
                onExpandir = { expandido = if (expandido == seguimiento.pedido.id) null else seguimiento.pedido.id },
                modifier = Modifier.animateItem(fadeInSpec = tween(DURACION_FUNDIDO), fadeOutSpec = tween(DURACION_FUNDIDO))
            )
        }
    }
}

@Composable
private fun TarjetaSeguimiento(seguimiento: SeguimientoUi, expandido: Boolean, onExpandir: () -> Unit, modifier: Modifier) {
    val pedido = seguimiento.pedido
    Card(onClick = onExpandir, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pedido N°${pedido.id}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                EtiquetaEstado(pedido.estado)
                Icon(
                    if (expandido) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expandido) "Ocultar detalle" else "Ver detalle"
                )
            }
            Text("${pedido.fecha} | ${pedido.total}", style = MaterialTheme.typography.bodyMedium)
            Text(pedido.entrega, style = MaterialTheme.typography.bodySmall)
            pedido.repartidor?.let { Text("Repartidor: $it", style = MaterialTheme.typography.bodySmall) }
            pedido.progreso?.let { ProgresoEntrega(it, Modifier.padding(top = 8.dp)) }

            AnimatedVisibility(
                expandido,
                enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
                exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
            ) {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pedido.lineas.forEach { Text("${it.descripcion}  ${it.precio}", style = MaterialTheme.typography.bodySmall) }
                    Text("Seguimiento", fontWeight = FontWeight.SemiBold)
                    seguimiento.eventos.forEach { EventoHistorial(it) }
                }
            }
        }
    }
}
