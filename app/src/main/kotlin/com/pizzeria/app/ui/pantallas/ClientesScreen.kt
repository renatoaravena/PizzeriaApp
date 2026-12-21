package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.CampoBusqueda
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.DialogoConfirmar
import com.pizzeria.app.ui.componentes.Etiqueta
import com.pizzeria.app.ui.componentes.FiltroChips
import com.pizzeria.app.ui.componentes.MensajeVacio
import com.pizzeria.app.ui.componentes.MenuOrden
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.viewmodel.ClienteUi
import com.pizzeria.app.viewmodel.FormularioCliente
import com.pizzeria.data.logic.FiltroClientes
import com.pizzeria.data.logic.OrdenClientes
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.MAX_PREFERENCIAS

@Composable
fun ClientesScreen(
    formulario: FormularioCliente,
    clientes: List<ClienteUi>,
    total: Int,
    filtro: FiltroClientes,
    cargando: Boolean,
    onCambio: (FormularioCliente) -> Unit,
    onGuardar: () -> Unit,
    onCancelarEdicion: () -> Unit,
    onEditar: (Int) -> Unit,
    onEliminar: (Int) -> Unit,
    onFiltro: (FiltroClientes) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var clienteAEliminar by rememberSaveable { mutableStateOf<Int?>(null) }
    var expandido by rememberSaveable { mutableStateOf<Int?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "formulario", contentType = "formulario") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // el título cambia con fundido al pasar de registrar a editar
                AnimatedContent(
                    formulario.editandoId != null,
                    transitionSpec = { fadeIn(tween(DURACION_FUNDIDO)) togetherWith fadeOut(tween(DURACION_FUNDIDO)) },
                    label = "modo"
                ) { editando ->
                    TituloSeccion(if (editando) "Editar cliente" else "Registrar cliente")
                }
                CampoTexto(formulario.nombre, "Nombre", formulario.errorNombre, "Solo letras y espacios") {
                    onCambio(formulario.copy(nombre = it))
                }
                CampoTexto(
                    formulario.telefono, "Teléfono móvil", formulario.errorTelefono,
                    formulario.telefonoFormateado?.let { "Se guardará como $it" } ?: "Ejemplo: 9 1234 5678",
                    KeyboardType.Phone
                ) { onCambio(formulario.copy(telefono = it)) }
                CampoTexto(formulario.correo, "Correo", formulario.errorCorreo, "Ejemplo: nombre@dominio.cl", KeyboardType.Email) {
                    onCambio(formulario.copy(correo = it))
                }
                CampoTexto(formulario.direccion, "Dirección", null, "Si se deja vacía, el cliente retira en el local") {
                    onCambio(formulario.copy(direccion = it))
                }
                CampoTexto(
                    formulario.preferencias, "Preferencias de compra", formulario.errorPreferencias,
                    "Ej: masa delgada, sin cebolla (${formulario.preferencias.length}/$MAX_PREFERENCIAS)",
                    unaLinea = false
                ) { onCambio(formulario.copy(preferencias = it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onGuardar()
                        },
                        enabled = formulario.esValido && !cargando,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (formulario.editandoId != null) "Guardar cambios" else "Registrar cliente")
                    }
                    AnimatedVisibility(formulario.editandoId != null, enter = fadeIn(), exit = fadeOut()) {
                        OutlinedButton(onClick = onCancelarEdicion) { Text("Cancelar edición") }
                    }
                }
            }
        }

        item(key = "filtros", contentType = "filtros") {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TituloSeccion("Clientes registrados ($total)")
                CampoBusqueda(filtro.texto, { onFiltro(filtro.copy(texto = it)) }, "Buscar por nombre, teléfono o correo")
                FiltroChips(
                    opciones = listOf<Pair<TipoEntrega?, String>>(null to "Todos", TipoEntrega.DOMICILIO to "Con dirección", TipoEntrega.RETIRO to "Retiro en local"),
                    elegido = filtro.tipoEntrega,
                    onElegir = { onFiltro(filtro.copy(tipoEntrega = it)) }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${clientes.size} resultados",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MenuOrden(OrdenClientes.entries, filtro.orden, { it.descripcion }) { onFiltro(filtro.copy(orden = it)) }
                }
            }
        }

        if (clientes.isEmpty()) {
            item(key = "vacio") { MensajeVacio("No hay clientes con estos filtros.", Modifier.animateItem()) }
        }

        items(clientes, key = { it.id }, contentType = { "cliente" }) { cliente ->
            TarjetaCliente(
                cliente = cliente,
                expandido = expandido == cliente.id,
                cargando = cargando,
                onExpandir = { expandido = if (expandido == cliente.id) null else cliente.id },
                onEditar = { onEditar(cliente.id) },
                onEliminar = { clienteAEliminar = cliente.id },
                modifier = Modifier.animateItem(fadeInSpec = tween(DURACION_FUNDIDO), fadeOutSpec = tween(DURACION_FUNDIDO))
            )
        }
    }

    clienteAEliminar?.let { id ->
        val nombre = clientes.find { it.id == id }?.nombre ?: "el cliente"
        DialogoConfirmar(
            titulo = "Eliminar a $nombre",
            texto = "Se quitan sus datos de la lista de clientes. Sus pedidos anteriores se conservan en el historial.",
            confirmar = "Eliminar",
            onConfirmar = {
                onEliminar(id)
                clienteAEliminar = null
            },
            onDescartar = { clienteAEliminar = null }
        )
    }
}

@Composable
private fun TarjetaCliente(
    cliente: ClienteUi,
    expandido: Boolean,
    cargando: Boolean,
    onExpandir: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier
) {
    Card(onClick = onExpandir, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(cliente.nombre, fontWeight = FontWeight.SemiBold)
                    Text(cliente.telefono, style = MaterialTheme.typography.bodyMedium)
                    Text(cliente.correo, style = MaterialTheme.typography.bodyMedium)
                }
                if (cliente.pedidosActivos > 0) {
                    val colores = MaterialTheme.colorScheme
                    Etiqueta("${cliente.pedidosActivos} activos", colores.primaryContainer, colores.onPrimaryContainer)
                }
                Icon(
                    if (expandido) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expandido) "Ocultar historial" else "Ver historial"
                )
            }
            Text(
                cliente.direccion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (cliente.preferencias.isNotBlank()) {
                Text("Preferencias: ${cliente.preferencias}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            // el historial aparece y desaparece con fade
            AnimatedVisibility(
                expandido,
                enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
                exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
            ) {
                Column(Modifier.padding(top = 8.dp)) {
                    Text("Historial de pedidos (${cliente.historial.size})", fontWeight = FontWeight.SemiBold)
                    if (cliente.historial.isEmpty()) Text("Sin pedidos todavía", style = MaterialTheme.typography.bodySmall)
                    cliente.historial.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = onEditar, enabled = !cargando) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar a ${cliente.nombre}")
                        }
                        IconButton(onClick = onEliminar, enabled = !cargando) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar a ${cliente.nombre}", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

// el error aparece mientras se escribe; si no hay error se muestra la ayuda
@Composable
private fun CampoTexto(
    valor: String,
    etiqueta: String,
    error: String?,
    ayuda: String,
    teclado: KeyboardType = KeyboardType.Text,
    unaLinea: Boolean = true,
    onCambio: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = { Text(error ?: ayuda) },
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        singleLine = unaLinea,
        modifier = Modifier.fillMaxWidth()
    )
}
