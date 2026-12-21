package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pizzeria.app.R
import com.pizzeria.app.ui.componentes.FilaDato
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.ui.theme.PizzeriaAppTheme
import com.pizzeria.app.viewmodel.ResumenUi

@Composable
fun InicioScreen(
    nombreUsuario: String,
    resumen: ResumenUi,
    onNuevoPedido: () -> Unit,
    onPedidos: () -> Unit,
    onClientes: () -> Unit,
    onRepartidores: () -> Unit,
    onProductos: () -> Unit,
    onActividad: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.logo_pizzeria),
            contentDescription = "Logotipo de la pizzería",
            modifier = Modifier.size(112.dp)
        )
        Spacer(Modifier.height(12.dp))
        Saludo(texto = if (nombreUsuario.isBlank()) "Bienvenidos a la mejor pizzería" else "Hola, $nombreUsuario")
        Text(
            "Administra pedidos, clientes, repartidores e inventario desde un solo lugar.",
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                TituloSeccion("Resumen del día")
                FilaDato("Clientes registrados", resumen.totalClientes.toString())
                FilaDato("Pedidos realizados", resumen.totalPedidos.toString())
                FilaDato("En preparación", resumen.pedidosPendientes.toString())
                FilaDato("En camino", resumen.pedidosEnCamino.toString())
                FilaDato("Repartidores disponibles", resumen.repartidoresDisponibles.toString())
                FilaDato("Último cliente", resumen.ultimoCliente)
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                FilaDato("Total vendido", resumen.totalVendido, destacado = true)

                AnimatedVisibility(resumen.promocion, enter = fadeIn(), exit = fadeOut()) {
                    Text(
                        "Promoción vigente: 15% en pizzas y bebidas",
                        modifier = Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                AnimatedVisibility(resumen.bajoStock != null, enter = fadeIn(), exit = fadeOut()) {
                    Text(
                        "Stock bajo: ${resumen.bajoStock.orEmpty()}",
                        modifier = Modifier.padding(top = 4.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                resumen.ultimaSincronizacion?.let {
                    Text(
                        "Última sincronización por Wi-Fi: $it",
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(onClick = onNuevoPedido, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Nuevo pedido")
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonMenu("Pedidos", Icons.Filled.ShoppingCart, onPedidos, Modifier.weight(1f))
            BotonMenu("Clientes", Icons.Filled.Person, onClientes, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonMenu("Repartidores", Icons.Filled.LocationOn, onRepartidores, Modifier.weight(1f))
            BotonMenu("Productos", Icons.AutoMirrored.Filled.List, onProductos, Modifier.weight(1f))
        }
        BotonMenu("Registro de eventos", Icons.Filled.DateRange, onActividad, Modifier.fillMaxWidth())
    }
}

@Composable
private fun BotonMenu(texto: String, icono: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(texto, maxLines = 1)
    }
}

// el saludo aparece con fade in (alpha de 0 a 1 en un segundo)
@Composable
fun Saludo(texto: String, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 1000),
        label = "saludo"
    )
    LaunchedEffect(Unit) { visible = true }

    Text(
        text = texto,
        modifier = modifier.alpha(alpha),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
}

@Preview(showBackground = true)
@Composable
private fun InicioPreview() {
    PizzeriaAppTheme {
        InicioScreen(
            nombreUsuario = "Administración",
            resumen = ResumenUi(3, 4, "Valentina Soto", "$55.105", 1, 1, 2, "Piña", true, null),
            onNuevoPedido = {}, onPedidos = {}, onClientes = {}, onRepartidores = {}, onProductos = {}, onActividad = {}
        )
    }
}
