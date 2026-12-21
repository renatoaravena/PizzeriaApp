package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.FiltroChips
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.viewmodel.ConsultaViewModel
import com.pizzeria.app.viewmodel.ProductoUi
import com.pizzeria.app.viewmodel.StockUi
import com.pizzeria.data.model.Producto.Categoria

@Composable
fun ProductosScreen(
    menu: Map<Categoria, List<ProductoUi>>,
    categoria: Categoria?,
    inventario: List<StockUi>,
    cargando: Boolean,
    onCategoria: (Categoria?) -> Unit,
    onReabastecer: (String) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "categorias") {
            Column {
                TituloSeccion("Menú")
                FiltroChips(
                    opciones = listOf<Pair<Categoria?, String>>(null to "Todo") + Categoria.entries.map { it to it.descripcion },
                    elegido = categoria,
                    onElegir = onCategoria
                )
            }
        }
        // cada categoría con su encabezado; al cambiar el filtro los productos aparecen con fade
        menu.forEach { (grupo, productos) ->
            item(key = "grupo_${grupo.name}") {
                Text(
                    grupo.descripcion,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .animateItem(fadeInSpec = tween(DURACION_FUNDIDO), fadeOutSpec = tween(DURACION_FUNDIDO)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(productos, key = { it.clave }) { producto ->
                TarjetaProducto(producto, Modifier.animateItem(fadeInSpec = tween(DURACION_FUNDIDO), fadeOutSpec = tween(DURACION_FUNDIDO)))
            }
        }

        item(key = "inventario") { TituloSeccion("Inventario", Modifier.padding(top = 16.dp)) }
        items(inventario, key = { "stock_${it.ingrediente}" }) { stock ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .animateItem(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stock.ingrediente)
                    Text(
                        if (stock.bajo) "${stock.cantidad} unidades (stock bajo)" else "${stock.cantidad} unidades",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (stock.bajo) MaterialTheme.colorScheme.secondary else Color.Unspecified
                    )
                }
                OutlinedButton(onClick = { onReabastecer(stock.ingrediente) }, enabled = !cargando) {
                    Text("+${ConsultaViewModel.UNIDADES_REABASTECER}")
                }
            }
        }
    }
}

@Composable
private fun TarjetaProducto(producto: ProductoUi, modifier: Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row {
                Text(producto.nombre, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(producto.precio, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Ingredientes: ${producto.ingredientes}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (producto.esPizza) {
                Text(
                    producto.precios.entries.joinToString(" | ") { (tamano, precio) -> "${tamano.descripcion} $precio" },
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (producto.promocion) {
                Text("Participa en la promoción", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
