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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.data.logic.STOCK_BAJO
import com.pizzeria.data.logic.esPromocionable
import com.pizzeria.data.model.Producto
import com.pizzeria.utils.formatearPesos

@Composable
fun ProductosScreen(
    menu: List<Producto>,
    inventario: Map<String, Int>,
    cargando: Boolean,
    onReabastecer: (String) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Menú", style = MaterialTheme.typography.titleLarge)
        }
        items(menu) { producto ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${producto.nombre} - ${formatearPesos(producto.precio)}", fontWeight = FontWeight.Bold)
                    Text("Categoría: ${producto.categoria.descripcion}")
                    Text("Ingredientes: " + producto.ingredientes.joinToString(", ") { it.nombre })
                    if (esPromocionable(producto)) {
                        Text("Con promoción")
                    }
                }
            }
        }

        item {
            Text(
                "Inventario",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        items(inventario.entries.toList()) { (ingrediente, stock) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$ingrediente: $stock",
                    modifier = Modifier.weight(1f),
                    // en rojo si quedan STOCK_BAJO (3) unidades o menos
                    color = if (stock <= STOCK_BAJO) MaterialTheme.colorScheme.error else Color.Unspecified
                )
                Button(onClick = { onReabastecer(ingrediente) }, enabled = !cargando) {
                    Text("+5")
                }
            }
        }
    }
}
