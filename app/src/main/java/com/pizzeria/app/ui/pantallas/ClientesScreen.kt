package com.pizzeria.app.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pizzeria.data.model.Cliente
import com.pizzeria.utils.errorCorreo
import com.pizzeria.utils.errorNombre
import com.pizzeria.utils.errorTelefono

@Composable
fun ClientesScreen(
    clientes: List<Cliente>,
    cargando: Boolean,
    onRegistrar: (String, String, String, String, () -> Unit) -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    // los errores solo se muestran después de apretar Registrar
    var mostrarErrores by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val errNombre = errorNombre(nombre)
    val errTelefono = errorTelefono(telefono)
    val errCorreo = errorCorreo(correo)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Registrar cliente", style = MaterialTheme.typography.titleLarge)
        }
        item {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                isError = mostrarErrores && errNombre != null,
                supportingText = { if (mostrarErrores && errNombre != null) Text(errNombre) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it },
                label = { Text("Teléfono") },
                placeholder = { Text("9 1234 5678") },
                isError = mostrarErrores && errTelefono != null,
                supportingText = { if (mostrarErrores && errTelefono != null) Text(errTelefono) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = correo,
                onValueChange = { correo = it },
                label = { Text("Correo") },
                isError = mostrarErrores && errCorreo != null,
                supportingText = { if (mostrarErrores && errCorreo != null) Text(errCorreo) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = direccion,
                onValueChange = { direccion = it },
                label = { Text("Dirección (vacío = retiro en local)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Button(
                onClick = {
                    focusManager.clearFocus()
                    mostrarErrores = true
                    if (errNombre == null && errTelefono == null && errCorreo == null) {
                        onRegistrar(nombre, telefono, correo, direccion) {
                            nombre = ""
                            telefono = ""
                            correo = ""
                            direccion = ""
                            mostrarErrores = false
                        }
                    }
                },
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar")
            }
        }

        item {
            Text(
                "Clientes registrados (${clientes.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        // lista invertida para que el último registrado salga arriba
        items(clientes.reversed()) { cliente ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(cliente.nombre, fontWeight = FontWeight.Bold)
                    Text("Teléfono: ${cliente.telefono}")
                    Text("Correo: ${cliente.correo}")
                    Text("Dirección: ${cliente.direccion}")
                }
            }
        }
    }
}
