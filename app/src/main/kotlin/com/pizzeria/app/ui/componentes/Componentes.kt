package com.pizzeria.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.theme.AzulMarino
import com.pizzeria.app.ui.theme.RojoLadrillo
import com.pizzeria.app.viewmodel.ActividadUi
import com.pizzeria.data.model.Pedido.EstadoPedido
import kotlinx.coroutines.launch

val ANCHO_MAXIMO = 640.dp
const val DURACION_FUNDIDO = 300

// Estructura común de todas las Activities: barra azul con franja roja, snackbar y ancho máximo en tablets
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPizzeria(
    titulo: String,
    onVolver: (() -> Unit)?,
    cargando: Boolean = false,
    mensaje: String? = null,
    onMensajeMostrado: () -> Unit = {},
    acciones: @Composable RowScope.() -> Unit = {},
    botonFlotante: @Composable () -> Unit = {},
    contenido: @Composable () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // se muestra en otro scope para que no se cancele cuando el mensaje vuelve a null
    LaunchedEffect(mensaje) {
        val texto = mensaje ?: return@LaunchedEffect
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(texto)
        }
        onMensajeMostrado()
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (onVolver != null) {
                            IconButton(onClick = onVolver) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                            }
                        }
                    },
                    actions = acciones,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AzulMarino,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
                Crossfade(cargando, animationSpec = tween(DURACION_FUNDIDO), label = "carga") { activo ->
                    if (activo) {
                        LinearProgressIndicator(Modifier.fillMaxWidth(), color = RojoLadrillo, trackColor = AzulMarino)
                    } else {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(RojoLadrillo)
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = botonFlotante
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("pantalla"),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                Modifier
                    .widthIn(max = ANCHO_MAXIMO)
                    .fillMaxSize()
                    .testTag("contenido")
            ) {
                contenido()
            }
        }
    }
}

@Composable
fun AccionBarra(texto: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
        Text(texto)
    }
}

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun FilaDato(etiqueta: String, valor: String, destacado: Boolean = false) {
    val peso = if (destacado) FontWeight.Bold else FontWeight.Normal
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(etiqueta, Modifier.weight(1f), fontWeight = peso)
        Text(valor, fontWeight = peso)
    }
}

@Composable
fun Etiqueta(texto: String, fondo: Color, contenido: Color, borde: Color? = null) {
    Surface(
        color = fondo,
        contentColor = contenido,
        shape = RoundedCornerShape(6.dp),
        border = borde?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            texto,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

// el cambio de estado se ve como un fundido entre etiquetas
@Composable
fun EtiquetaEstado(estado: EstadoPedido) {
    val colores = MaterialTheme.colorScheme
    Crossfade(estado, animationSpec = tween(DURACION_FUNDIDO), label = "estado") { actual ->
        when (actual) {
            EstadoPedido.EN_PREPARACION -> Etiqueta(actual.descripcion, colores.surface, colores.onSurface, colores.outline)
            EstadoPedido.LISTO -> Etiqueta(actual.descripcion, colores.primaryContainer, colores.onPrimaryContainer)
            EstadoPedido.EN_CAMINO -> Etiqueta(actual.descripcion, colores.primary, colores.onPrimary)
            EstadoPedido.ENTREGADO -> Etiqueta(actual.descripcion, colores.outline, colores.surface)
            EstadoPedido.CANCELADO -> Etiqueta(actual.descripcion, colores.secondaryContainer, colores.onSecondaryContainer)
        }
    }
}

@Composable
fun BotonCancelar(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, texto: String = "Cancelar") {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
    ) {
        Text(texto)
    }
}

// para acciones que no se pueden deshacer
@Composable
fun DialogoConfirmar(
    titulo: String,
    texto: String,
    confirmar: String,
    onConfirmar: () -> Unit,
    onDescartar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDescartar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
            ) { Text(confirmar) }
        },
        dismissButton = { TextButton(onClick = onDescartar) { Text("Volver") } }
    )
}

@Composable
fun DialogoCancelar(pedidoId: Int, onConfirmar: () -> Unit, onDescartar: () -> Unit) {
    DialogoConfirmar(
        titulo = "Cancelar pedido N°$pedidoId",
        texto = "Los ingredientes vuelven al inventario y el pedido no se podrá retomar.",
        confirmar = "Cancelar pedido",
        onConfirmar = onConfirmar,
        onDescartar = onDescartar
    )
}

@Composable
fun CampoBusqueda(valor: String, onCambio: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            AnimatedVisibility(valor.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                IconButton(onClick = { onCambio("") }) { Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda") }
            }
        },
        singleLine = true,
        modifier = modifier
            .fillMaxWidth()
            .testTag("busqueda")
    )
}

// fila de chips con desplazamiento horizontal; el valor null representa "Todos"
@Composable
fun <T> FiltroChips(opciones: List<Pair<T, String>>, elegido: T, onElegir: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        opciones.forEach { (valor, texto) ->
            FilterChip(selected = valor == elegido, onClick = { onElegir(valor) }, label = { Text(texto) })
        }
    }
}

@Composable
fun <T> MenuOrden(opciones: List<T>, elegido: T, descripcion: (T) -> String, onElegir: (T) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { abierto = true }) {
            Text("Orden: ${descripcion(elegido)}")
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(descripcion(opcion), fontWeight = if (opcion == elegido) FontWeight.Bold else null) },
                    onClick = {
                        onElegir(opcion)
                        abierto = false
                    }
                )
            }
        }
    }
}

@Composable
fun MensajeVacio(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// el avance se anima entre una actualización y otra del repartidor
@Composable
fun ProgresoEntrega(progreso: Float, modifier: Modifier = Modifier) {
    val animado by animateFloatAsState(progreso, animationSpec = tween(900), label = "progreso")
    Column(modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { animado },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            if (progreso >= 0.75f) "Por llegar (${(progreso * 100).toInt()}%)" else "En ruta (${(progreso * 100).toInt()}%)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// mensaje de error que aparece y desaparece con fundido
@Composable
fun MensajeError(texto: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = texto != null,
        enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
        exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = RoundedCornerShape(8.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(texto.orEmpty(), Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// un punto de la línea de tiempo del historial
@Composable
fun EventoHistorial(evento: ActividadUi, acciones: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(10.dp)
                .background(
                    if (evento.editable) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    CircleShape
                )
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(evento.descripcion, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${evento.fechaHora} | ${evento.tipo.descripcion} | ${evento.autor}" + if (evento.editada) " | editada" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        acciones()
    }
}
