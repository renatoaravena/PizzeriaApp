package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.pizzeria.app.ui.componentes.BotonCancelar
import com.pizzeria.app.ui.componentes.CampoBusqueda
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.DialogoCancelar
import com.pizzeria.app.ui.componentes.DialogoConfirmar
import com.pizzeria.app.ui.componentes.EtiquetaEstado
import com.pizzeria.app.ui.componentes.FiltroChips
import com.pizzeria.app.ui.componentes.MensajeVacio
import com.pizzeria.app.ui.componentes.MenuOrden
import com.pizzeria.app.ui.componentes.ProgresoEntrega
import com.pizzeria.app.viewmodel.PedidoUi
import com.pizzeria.data.logic.FiltroPedidos
import com.pizzeria.data.logic.OrdenPedidos
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.TipoEntrega

@Composable
fun PedidosScreen(
    pedidos: List<PedidoUi>,
    filtro: FiltroPedidos,
    conteo: Map<EstadoPedido, Int>,
    cargando: Boolean,
    onFiltro: (FiltroPedidos) -> Unit,
    onAbrir: (Int) -> Unit,
    onAvanzar: (Int) -> Unit,
    onCancelar: (Int) -> Unit,
    onEliminar: (Int) -> Unit
) {
    var pedidoACancelar by rememberSaveable { mutableStateOf<Int?>(null) }
    var pedidoAEliminar by rememberSaveable { mutableStateOf<Int?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "filtros", contentType = "filtros") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoBusqueda(filtro.texto, { onFiltro(filtro.copy(texto = it)) }, "Buscar por cliente, teléfono o N°")
                FiltroChips(
                    opciones = listOf<Pair<EstadoPedido?, String>>(null to "Todos (${conteo.values.sum()})") +
                            EstadoPedido.entries.map { it to "${it.descripcion} (${conteo[it] ?: 0})" },
                    elegido = filtro.estado,
                    onElegir = { onFiltro(filtro.copy(estado = it)) }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FiltroChips(
                        opciones = listOf<Pair<TipoEntrega?, String>>(null to "Toda entrega", TipoEntrega.DOMICILIO to "Domicilio", TipoEntrega.RETIRO to "Retiro"),
                        elegido = filtro.tipoEntrega,
                        onElegir = { onFiltro(filtro.copy(tipoEntrega = it)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${pedidos.size} pedidos | toca uno para ver el detalle",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MenuOrden(OrdenPedidos.entries, filtro.orden, { it.descripcion }) { onFiltro(filtro.copy(orden = it)) }
                }
            }
        }

        if (pedidos.isEmpty()) {
            item(key = "vacio") { MensajeVacio("No hay pedidos con estos filtros.", Modifier.animateItem()) }
        }

        // al filtrar, los pedidos entran y salen con fade
        items(pedidos, key = { it.id }, contentType = { "pedido" }) { pedido ->
            TarjetaPedido(
                pedido = pedido,
                cargando = cargando,
                onAbrir = { onAbrir(pedido.id) },
                onAvanzar = { onAvanzar(pedido.id) },
                onCancelar = { pedidoACancelar = pedido.id },
                onEliminar = { pedidoAEliminar = pedido.id },
                modifier = Modifier.animateItem(fadeInSpec = tween(DURACION_FUNDIDO), fadeOutSpec = tween(DURACION_FUNDIDO))
            )
        }
    }

    pedidoACancelar?.let { id ->
        DialogoCancelar(
            pedidoId = id,
            onConfirmar = {
                onCancelar(id)
                pedidoACancelar = null
            },
            onDescartar = { pedidoACancelar = null }
        )
    }
    pedidoAEliminar?.let { id ->
        DialogoConfirmar(
            titulo = "Eliminar pedido N°$id",
            texto = "El pedido desaparece de la lista. Su historial se conserva en el registro de eventos.",
            confirmar = "Eliminar",
            onConfirmar = {
                onEliminar(id)
                pedidoAEliminar = null
            },
            onDescartar = { pedidoAEliminar = null }
        )
    }
}

@Composable
private fun TarjetaPedido(
    pedido: PedidoUi,
    cargando: Boolean,
    onAbrir: () -> Unit,
    onAvanzar: () -> Unit,
    onCancelar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier
) {
    Card(onClick = onAbrir, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pedido.cliente,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                EtiquetaEstado(pedido.estado)
            }
            Text(
                "Pedido N°${pedido.id} | ${pedido.fecha} | ${pedido.total}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(pedido.entrega, style = MaterialTheme.typography.bodySmall)
            pedido.progreso?.let { ProgresoEntrega(it, Modifier.padding(top = 8.dp)) }

            if (pedido.accion != null || pedido.puedeCancelar || pedido.puedeEliminar) {
                Row(
                    Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pedido.accion?.let { texto ->
                        Button(onClick = onAvanzar, enabled = !cargando) { Text(texto) }
                    }
                    if (pedido.puedeCancelar) {
                        BotonCancelar(enabled = !cargando, onClick = onCancelar)
                    }
                    Spacer(Modifier.weight(1f))
                    if (pedido.puedeEliminar) {
                        IconButton(onClick = onEliminar, enabled = !cargando) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Eliminar pedido ${pedido.id}",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
