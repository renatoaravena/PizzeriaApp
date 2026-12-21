package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.FilaDato
import com.pizzeria.app.ui.componentes.PreferenciasEntrega
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.viewmodel.ClienteUi
import com.pizzeria.app.viewmodel.FormularioPedido
import com.pizzeria.app.viewmodel.NuevoPedidoViewModel
import com.pizzeria.app.viewmodel.ProductoUi
import com.pizzeria.app.viewmodel.ValidacionPedido
import com.pizzeria.app.viewmodel.claveProducto
import com.pizzeria.data.model.Tamano
import com.pizzeria.data.model.TipoEntrega
import java.time.LocalTime

@Composable
fun NuevoPedidoScreen(
    clientes: List<ClienteUi>,
    menu: List<ProductoUi>,
    formulario: FormularioPedido,
    validacion: ValidacionPedido,
    cargando: Boolean,
    onElegirCliente: (Int) -> Unit,
    onTamano: (String, Tamano) -> Unit,
    onCantidad: (String, Int) -> Unit,
    onNotas: (String) -> Unit,
    onEntrega: (TipoEntrega) -> Unit,
    onHorario: (LocalTime?) -> Unit,
    onIndicaciones: (String) -> Unit,
    onConfirmar: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val elegido = clientes.find { it.id == formulario.clienteId }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SelectorCliente(clientes = clientes, elegido = elegido, onElegir = onElegirCliente)
        AnimatedVisibility(elegido?.preferencias?.isNotBlank() == true, enter = fadeIn(), exit = fadeOut()) {
            Text(
                "Preferencias: ${elegido?.preferencias.orEmpty()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        TituloSeccion("Productos")
        menu.forEach { producto ->
            if (producto.esPizza) {
                FilaPizza(producto, formulario, onTamano, onCantidad)
            } else {
                FilaProducto(
                    nombre = producto.nombre,
                    detalle = "${producto.precio} | ${producto.categoria.descripcion}",
                    cantidad = formulario.cantidades[producto.clave] ?: 0,
                    onCantidad = { onCantidad(producto.clave, it) }
                )
            }
            HorizontalDivider()
        }
        if (validacion.cantidadProductos == 0) {
            Text(
                "Agrega al menos un producto",
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(
            validacion.faltantes.isNotEmpty(),
            enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
            exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
        ) {
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Stock insuficiente", fontWeight = FontWeight.SemiBold)
                    validacion.faltantes.forEach { Text(it) }
                }
            }
        }

        TituloSeccion("Entrega", Modifier.padding(top = 12.dp))
        if (elegido == null) {
            Text("Elige un cliente para definir la entrega.", style = MaterialTheme.typography.bodySmall)
        } else {
            PreferenciasEntrega(
                tipo = validacion.tipoEntrega,
                permiteDomicilio = !elegido.esRetiro,
                horario = formulario.horario,
                indicaciones = formulario.indicaciones,
                error = validacion.errorEntrega,
                onTipo = onEntrega,
                onHorario = onHorario,
                onIndicaciones = onIndicaciones
            )
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = formulario.notas,
            onValueChange = onNotas,
            label = { Text("Notas (opcional)") },
            isError = validacion.errorNotas != null,
            supportingText = {
                Text(validacion.errorNotas ?: "${formulario.notas.length}/${NuevoPedidoViewModel.MAX_NOTAS}")
            },
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("notas")
        )

        AnimatedVisibility(
            validacion.totales != null,
            enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
            exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
        ) {
            val totales = validacion.totales
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    validacion.resumen.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    if (totales != null) {
                        FilaDato("Subtotal", totales.subtotal)
                        FilaDato("Descuentos", totales.descuentos)
                        FilaDato("IVA (19%)", totales.iva)
                        FilaDato("Total", totales.total, destacado = true)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                focusManager.clearFocus()
                onConfirmar()
            },
            enabled = validacion.esValida && !cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Confirmar pedido")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorCliente(clientes: List<ClienteUi>, elegido: ClienteUi?, onElegir: (Int) -> Unit) {
    var abierto by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = elegido?.nombre ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Cliente") },
            placeholder = { Text("Selecciona un cliente") },
            supportingText = { Text(elegido?.direccion ?: "Obligatorio") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            clientes.forEach { cliente ->
                DropdownMenuItem(
                    text = { Text(cliente.nombre) },
                    onClick = {
                        onElegir(cliente.id)
                        abierto = false
                    }
                )
            }
        }
    }
}

// cada tamaño lleva su propia cantidad; el contador muestra la del tamaño elegido
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaPizza(
    producto: ProductoUi,
    formulario: FormularioPedido,
    onTamano: (String, Tamano) -> Unit,
    onCantidad: (String, Int) -> Unit
) {
    val tamano = formulario.tamanoDe(producto.nombre)
    val clave = claveProducto(producto.nombre, tamano)
    Column(Modifier.padding(vertical = 4.dp)) {
        FilaProducto(
            nombre = "Pizza ${producto.nombre}",
            detalle = "${producto.precios[tamano]} | ${producto.ingredientes}",
            cantidad = formulario.cantidades[clave] ?: 0,
            onCantidad = { onCantidad(clave, it) }
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Tamano.entries.forEachIndexed { indice, opcion ->
                val cantidad = formulario.cantidades[claveProducto(producto.nombre, opcion)] ?: 0
                SegmentedButton(
                    selected = opcion == tamano,
                    onClick = { onTamano(producto.nombre, opcion) },
                    shape = SegmentedButtonDefaults.itemShape(indice, Tamano.entries.size),
                    label = { Text(if (cantidad > 0) "${opcion.descripcion} ($cantidad)" else opcion.descripcion, maxLines = 1) }
                )
            }
        }
    }
}

@Composable
private fun FilaProducto(nombre: String, detalle: String, cantidad: Int, onCantidad: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(nombre)
            Text(
                detalle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val colores = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        FilledTonalIconButton(onClick = { onCantidad(cantidad - 1) }, enabled = cantidad > 0, colors = colores) {
            Text("-", fontWeight = FontWeight.Bold)
        }
        Text(
            cantidad.toString(),
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold
        )
        FilledTonalIconButton(
            onClick = { onCantidad(cantidad + 1) },
            enabled = cantidad < NuevoPedidoViewModel.MAX_UNIDADES,
            colors = colores
        ) { Text("+", fontWeight = FontWeight.Bold) }
    }
}
