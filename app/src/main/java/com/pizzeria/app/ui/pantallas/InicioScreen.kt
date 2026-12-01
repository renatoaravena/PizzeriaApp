package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.theme.PizzeriaAppTheme
import com.pizzeria.data.repository.ResumenPizzeria
import com.pizzeria.utils.formatearPesos

@Composable
fun InicioScreen(
    resumen: ResumenPizzeria,
    cargando: Boolean,
    onGenerarResumen: () -> Unit,
    onNuevoPedido: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Greeting()
        Spacer(Modifier.height(16.dp))

        Text("Resumen del día", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Clientes registrados: ${resumen.totalClientes}")
                Text("Pedidos realizados: ${resumen.totalPedidos}")
                Text("Último cliente registrado: ${resumen.ultimoCliente ?: "-"}")
                Text("Pedidos en preparación: ${resumen.pedidosPendientes}")
                Text("Total vendido: ${formatearPesos(resumen.totalVendido)}")
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(resumen.mensaje)

        if (resumen.promocionVigente) {
            Spacer(Modifier.height(8.dp))
            Text("Hay promoción: 15% de descuento en pizzas y bebidas")
        }
        if (resumen.ingredientesBajoStock.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Quedan pocos: " + resumen.ingredientesBajoStock.joinToString(", "),
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(16.dp))
        Button(onClick = onGenerarResumen, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Generar resumen")
        }
        OutlinedButton(onClick = onNuevoPedido, modifier = Modifier.fillMaxWidth()) {
            Text("Nuevo pedido")
        }
    }
}

// Bienvenida con fade in: el alpha pasa de 0 a 1 en un segundo al abrir la pantalla
@Composable
fun Greeting(modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 1000),
        label = "fadeIn"
    )

    LaunchedEffect(Unit) {
        visible = true
    }

    Text(
        text = "Bienvenidos a la mejor pizzería de la ciudad",
        modifier = modifier.alpha(alpha),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    PizzeriaAppTheme {
        Greeting()
    }
}
