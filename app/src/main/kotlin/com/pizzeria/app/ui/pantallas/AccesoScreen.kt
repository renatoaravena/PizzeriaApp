package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pizzeria.app.R
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.MensajeError
import com.pizzeria.app.viewmodel.FormularioAcceso
import com.pizzeria.app.viewmodel.PasoAcceso
import com.pizzeria.utils.LARGO_MINIMO_CONTRASENA

@Composable
fun AccesoScreen(
    paso: PasoAcceso,
    formulario: FormularioAcceso,
    error: String?,
    cargando: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onIngresar: () -> Unit,
    onIrARecuperar: () -> Unit,
    onSolicitarCodigo: () -> Unit,
    onRestablecer: () -> Unit,
    onVolver: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.logo_pizzeria),
            contentDescription = "Logotipo de la pizzería",
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(12.dp))
        Saludo(texto = "PizzeriaApp")
        Text(
            "Acceso para el personal autorizado y los clientes registrados",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        // cada paso entra con fade in y el anterior sale con fade out
        AnimatedContent(
            targetState = paso,
            transitionSpec = { fadeIn(tween(DURACION_FUNDIDO)) togetherWith fadeOut(tween(DURACION_FUNDIDO)) },
            label = "paso"
        ) { actual ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (actual) {
                        PasoAcceso.INGRESO -> Ingreso(formulario, cargando, onCambio, onIngresar, onIrARecuperar)
                        PasoAcceso.SOLICITAR_CODIGO -> SolicitarCodigo(formulario, cargando, onCambio, onSolicitarCodigo, onVolver)
                        PasoAcceso.NUEVA_CONTRASENA -> NuevaContrasena(formulario, cargando, onCambio, onRestablecer, onSolicitarCodigo, onVolver)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        MensajeError(error, Modifier.testTag("errorAcceso"))
    }
}

@Composable
private fun ColumnScope.Ingreso(
    formulario: FormularioAcceso,
    cargando: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onIngresar: () -> Unit,
    onIrARecuperar: () -> Unit
) {
    val focus = LocalFocusManager.current
    Text("Iniciar sesión", style = MaterialTheme.typography.titleLarge)
    CampoCorreo(formulario.correo, formulario.errorCorreo) { onCambio(formulario.copy(correo = it)) }
    CampoContrasena(
        valor = formulario.contrasena,
        etiqueta = "Contraseña",
        error = null,
        ayuda = null,
        etiquetaPrueba = "contrasena",
        accion = ImeAction.Done,
        onListo = {
            focus.clearFocus()
            onIngresar()
        }
    ) { onCambio(formulario.copy(contrasena = it)) }
    Button(
        onClick = {
            focus.clearFocus()
            onIngresar()
        },
        enabled = formulario.puedeIngresar && !cargando,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Ingresar") }
    TextButton(onClick = onIrARecuperar, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text("¿Olvidaste tu contraseña?")
    }
}

@Composable
private fun ColumnScope.SolicitarCodigo(
    formulario: FormularioAcceso,
    cargando: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onSolicitar: () -> Unit,
    onVolver: () -> Unit
) {
    Text("Recuperar contraseña", style = MaterialTheme.typography.titleLarge)
    Text(
        "Te enviaremos un código de verificación de 6 dígitos. También sirve para crear la contraseña de una cuenta de cliente nueva.",
        style = MaterialTheme.typography.bodyMedium
    )
    CampoCorreo(formulario.correo, formulario.errorCorreo) { onCambio(formulario.copy(correo = it)) }
    Button(onClick = onSolicitar, enabled = formulario.puedePedirCodigo && !cargando, modifier = Modifier.fillMaxWidth()) {
        Text("Enviar código")
    }
    TextButton(onClick = onVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Volver al ingreso") }
}

@Composable
private fun ColumnScope.NuevaContrasena(
    formulario: FormularioAcceso,
    cargando: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onRestablecer: () -> Unit,
    onReenviar: () -> Unit,
    onVolver: () -> Unit
) {
    Text("Nueva contraseña", style = MaterialTheme.typography.titleLarge)
    Text("Código enviado a ${formulario.correo.trim()}", style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
        value = formulario.codigo,
        onValueChange = { texto -> onCambio(formulario.copy(codigo = texto.filter { it.isDigit() }.take(6))) },
        label = { Text("Código de verificación") },
        supportingText = { Text("${formulario.codigo.length}/6 dígitos") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codigo")
    )
    CampoContrasena(
        valor = formulario.nueva,
        etiqueta = "Nueva contraseña",
        error = formulario.errorNueva,
        ayuda = "Mínimo $LARGO_MINIMO_CONTRASENA caracteres, con letras y números",
        etiquetaPrueba = "nueva"
    ) { onCambio(formulario.copy(nueva = it)) }
    CampoContrasena(
        valor = formulario.confirmacion,
        etiqueta = "Repite la contraseña",
        error = formulario.errorConfirmacion,
        ayuda = null,
        etiquetaPrueba = "confirmacion",
        accion = ImeAction.Done
    ) { onCambio(formulario.copy(confirmacion = it)) }
    Button(onClick = onRestablecer, enabled = formulario.puedeRestablecer && !cargando, modifier = Modifier.fillMaxWidth()) {
        Text("Guardar contraseña")
    }
    TextButton(onClick = onReenviar, enabled = !cargando, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text("Reenviar código")
    }
    TextButton(onClick = onVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Volver al ingreso") }
}

@Composable
private fun CampoCorreo(valor: String, error: String?, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text("Correo") },
        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("correo")
    )
}

@Composable
private fun CampoContrasena(
    valor: String,
    etiqueta: String,
    error: String?,
    ayuda: String?,
    etiquetaPrueba: String,
    accion: ImeAction = ImeAction.Next,
    onListo: () -> Unit = {},
    onCambio: (String) -> Unit
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val icono: ImageVector = Icons.Filled.Lock
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, contentDescription = null) },
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) {
                Text(if (visible) "Ocultar" else "Mostrar", fontWeight = FontWeight.Normal)
            }
        },
        isError = error != null,
        supportingText = (error ?: ayuda)?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = accion),
        keyboardActions = KeyboardActions(onDone = { onListo() }),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(etiquetaPrueba)
    )
}
