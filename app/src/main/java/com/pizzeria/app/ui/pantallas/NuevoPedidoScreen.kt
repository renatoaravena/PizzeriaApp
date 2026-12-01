package com.pizzeria.app.ui.pantallas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.data.logic.calcularTotalPedido
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Producto
import com.pizzeria.utils.formatearPesos
import java.time.LocalDate

@Composable
fun NuevoPedidoScreen(
    clientes: List<Cliente>,
    menu: List<Producto>,
    cargando: Boolean,
    onConfirmar: (Cliente, Map<Producto, Int>, String, () -> Unit) -> Unit
) {
    var clienteElegido by remember { mutableStateOf<Cliente?>(null) }
    var menuClientesAbierto by remember { mutableStateOf(false) }
    val cantidades = remember { mutableStateMapOf<Producto, Int>() }
    var notas by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val productos = cantidades.flatMap { (producto, cantidad) -> List(cantidad) { producto } }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Cliente", style = MaterialTheme.typography.titleLarge)
        Box {
            OutlinedButton(onClick = { menuClientesAbierto = true }, modifier = Modifier.fillMaxWidth()) {
                Text(clienteElegido?.nombre ?: "Seleccionar cliente")
            }
            DropdownMenu(expanded = menuClientesAbierto, onDismissRequest = { menuClientesAbierto = false }) {
                clientes.forEach { cliente ->
                    DropdownMenuItem(
                        text = { Text(cliente.nombre) },
                        onClick = {
                            clienteElegido = cliente
                            menuClientesAbierto = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Productos", style = MaterialTheme.typography.titleLarge)
        menu.forEach { producto ->
            val cantidad = cantidades[producto] ?: 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${producto.nombre} (${formatearPesos(producto.precio)})", modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    if (cantidad <= 1) cantidades.remove(producto) else cantidades[producto] = cantidad - 1
                }) { Text("-") }
                Text(cantidad.toString())
                TextButton(onClick = { cantidades[producto] = cantidad + 1 }) { Text("+") }
            }
        }

        OutlinedTextField(
            value = notas,
            onValueChange = { notas = it },
            label = { Text("Notas (opcional)") },
            modifier = Modifier.fillMaxWidth()
        )

        // usa calcularTotalPedido del módulo data, así el total es el mismo que se guarda
        if (productos.isNotEmpty()) {
            val totales = calcularTotalPedido(productos, LocalDate.now())
            Spacer(Modifier.height(16.dp))
            Text("Subtotal: ${formatearPesos(totales.subtotal)}")
            Text("Descuentos: -${formatearPesos(totales.descuento)}")
            Text("IVA: ${formatearPesos(totales.impuestos)}")
            Text("Total: ${formatearPesos(totales.total)}", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                focusManager.clearFocus()
                val cliente = clienteElegido
                if (cliente != null) {
                    onConfirmar(cliente, cantidades.toMap(), notas) {
                        cantidades.clear()
                        notas = ""
                    }
                }
            },
            enabled = clienteElegido != null && productos.isNotEmpty() && !cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Confirmar pedido")
        }
    }
}
