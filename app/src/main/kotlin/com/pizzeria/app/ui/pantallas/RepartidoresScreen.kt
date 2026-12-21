package com.pizzeria.app.ui.pantallas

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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.Etiqueta
import com.pizzeria.app.ui.componentes.ProgresoEntrega
import com.pizzeria.app.viewmodel.RepartidorUi

@Composable
fun RepartidoresScreen(
    repartidores: List<RepartidorUi>,
    onVerPedido: (Int) -> Unit,
    onLlamar: (String) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Ordenados por distancia al local. Al despachar se asigna el disponible más cercano.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(repartidores, key = { it.nombre }) { repartidor ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            repartidor.nombre,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val colores = MaterialTheme.colorScheme
                        if (repartidor.disponible) {
                            Etiqueta("Disponible", colores.primaryContainer, colores.onPrimaryContainer)
                        } else {
                            Etiqueta("En reparto", colores.secondaryContainer, colores.onSecondaryContainer)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(repartidor.distancia, style = MaterialTheme.typography.bodyMedium)
                            Text(repartidor.telefono, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { onLlamar(repartidor.telefono) }) {
                            Icon(
                                Icons.Filled.Call,
                                contentDescription = "Llamar a ${repartidor.nombre}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    repartidor.pedidoId?.let { id ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Lleva el pedido N°$id a ${repartidor.destino}",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = { onVerPedido(id) }) { Text("Ver pedido") }
                        }
                        repartidor.progreso?.let { ProgresoEntrega(it) }
                    }
                }
            }
        }
    }
}
