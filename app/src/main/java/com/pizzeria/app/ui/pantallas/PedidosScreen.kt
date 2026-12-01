package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.utils.formatearFecha
import com.pizzeria.utils.formatearPesos

@Composable
fun PedidosScreen(
    pedidos: List<Pedido>,
    cargando: Boolean,
    onNuevoPedido: () -> Unit,
    onAvanzarEstado: (Pedido) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Button(onClick = onNuevoPedido, modifier = Modifier.fillMaxWidth()) {
                Text("Nuevo pedido")
            }
        }
        item {
            Text("Toca un pedido para ver el detalle")
        }
        items(pedidos.reversed(), key = { it.id }) { pedido ->
            PedidoItem(pedido, cargando, onAvanzarEstado)
        }
    }
}

@Composable
fun PedidoItem(pedido: Pedido, cargando: Boolean, onAvanzarEstado: (Pedido) -> Unit) {
    var verDetalle by rememberSaveable(pedido.id) { mutableStateOf(false) }
    val totales = pedido.calcularTotal()

    Card(onClick = { verDetalle = !verDetalle }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Pedido N°${pedido.id} - ${pedido.cliente.nombre}", fontWeight = FontWeight.Bold)
            Text("Fecha: ${formatearFecha(pedido.fecha)}")
            Text("Estado: ${pedido.estado.descripcion}")
            Text("Total: ${formatearPesos(totales.total)}")

            // el detalle se muestra y se oculta con fade al tocar la tarjeta
            AnimatedVisibility(visible = verDetalle, enter = fadeIn(), exit = fadeOut()) {
                Column {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    pedido.productosAgrupados().forEach { (producto, cantidad) ->
                        Text("$cantidad x ${producto.nombre}  ${formatearPesos(producto.precio * cantidad)}")
                    }
                    Text("Subtotal: ${formatearPesos(totales.subtotal)}")
                    if (totales.descuentoCantidad > 0) {
                        Text("Descuento por cantidad: -${formatearPesos(totales.descuentoCantidad)}")
                    }
                    if (totales.descuentoPromocion > 0) {
                        Text("Descuento promoción: -${formatearPesos(totales.descuentoPromocion)}")
                    }
                    Text("IVA: ${formatearPesos(totales.impuestos)}")

                    val entrega = when {
                        pedido.cliente.esRetiroEnLocal -> "Retiro en local"
                        pedido.repartidor != null -> "Repartidor: ${pedido.repartidor?.nombre}"
                        else -> "Sin repartidor"
                    }
                    Text(entrega)
                    Text("Notas: ${pedido.notas ?: "sin notas"}")

                    val textoBoton = when (pedido.estado) {
                        EstadoPedido.EN_PREPARACION -> "Despachar"
                        EstadoPedido.LISTO -> "Marcar retirado"
                        EstadoPedido.EN_CAMINO -> "Marcar entregado"
                        EstadoPedido.ENTREGADO -> null
                    }
                    if (textoBoton != null) {
                        Button(onClick = { onAvanzarEstado(pedido) }, enabled = !cargando) {
                            Text(textoBoton)
                        }
                    }
                }
            }
        }
    }
}
