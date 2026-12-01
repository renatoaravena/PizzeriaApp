package com.pizzeria.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.pantallas.ClientesScreen
import com.pizzeria.app.ui.pantallas.InicioScreen
import com.pizzeria.app.ui.pantallas.NuevoPedidoScreen
import com.pizzeria.app.ui.pantallas.PedidosScreen
import com.pizzeria.app.ui.pantallas.ProductosScreen
import com.pizzeria.data.repository.ResumenPizzeria
import kotlinx.coroutines.launch

// título e ícono de cada pantalla, se usan en la barra superior y en el menú
enum class Pantalla(val titulo: String, val icono: ImageVector) {
    INICIO("Inicio", Icons.Filled.Home),
    CLIENTES("Clientes", Icons.Filled.Person),
    PRODUCTOS("Productos", Icons.AutoMirrored.Filled.List),
    PEDIDOS("Pedidos", Icons.Filled.ShoppingCart),
    NUEVO_PEDIDO("Nuevo pedido", Icons.Filled.Add)
}

@Composable
fun PizzeriaApp(viewModel: PizzeriaViewModel = viewModel()) {
    val carga by viewModel.carga.observeAsState(EstadoCarga())
    val datosListos by viewModel.datosListos.observeAsState(false)
    val resumen by viewModel.resumen.observeAsState(ResumenPizzeria.VACIO)
    val clientes by viewModel.clientes.observeAsState(emptyList())
    val menu by viewModel.menu.observeAsState(emptyList())
    val pedidos by viewModel.pedidos.observeAsState(emptyList())
    val inventario by viewModel.inventario.observeAsState(emptyMap())
    val mensaje by viewModel.mensaje.observeAsState()

    var pantalla by rememberSaveable { mutableStateOf(Pantalla.INICIO) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // el snackbar se lanza en otro scope para que no se cancele cuando el mensaje vuelve a null
    LaunchedEffect(mensaje) {
        val texto = mensaje ?: return@LaunchedEffect
        scope.launch { snackbarHostState.showSnackbar(texto) }
        viewModel.mensajeMostrado()
    }

    // atrás vuelve al inicio, o a Pedidos si estoy en Nuevo pedido
    BackHandler(enabled = pantalla != Pantalla.INICIO) {
        pantalla = if (pantalla == Pantalla.NUEVO_PEDIDO) Pantalla.PEDIDOS else Pantalla.INICIO
    }

    Scaffold(
        topBar = {
            BarraSuperior(
                pantalla = pantalla,
                habilitado = datosListos,
                onNavegar = { pantalla = it },
                onVolver = { pantalla = Pantalla.INICIO },
                onGenerarResumen = {
                    pantalla = Pantalla.INICIO
                    viewModel.generarResumen()
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // solo se ve en la primera carga y se va con fade out
            AnimatedVisibility(visible = !datosListos, exit = fadeOut(tween(500))) {
                PantallaCarga(carga)
            }

            // solo la pantalla actual es visible: entra con fade in (600 ms) y la anterior sale con fade out (300 ms)
            Pantalla.entries.forEach { p ->
                AnimatedVisibility(
                    visible = datosListos && pantalla == p,
                    enter = fadeIn(tween(durationMillis = 600, delayMillis = 200)),
                    exit = fadeOut(tween(durationMillis = 300))
                ) {
                    when (p) {
                        Pantalla.INICIO -> InicioScreen(
                            resumen = resumen,
                            cargando = carga.cargando,
                            onGenerarResumen = { viewModel.generarResumen() },
                            onNuevoPedido = { pantalla = Pantalla.NUEVO_PEDIDO }
                        )

                        Pantalla.CLIENTES -> ClientesScreen(
                            clientes = clientes,
                            cargando = carga.cargando,
                            onRegistrar = viewModel::registrarCliente
                        )

                        Pantalla.PRODUCTOS -> ProductosScreen(
                            menu = menu,
                            inventario = inventario,
                            cargando = carga.cargando,
                            onReabastecer = viewModel::reabastecer
                        )

                        Pantalla.PEDIDOS -> PedidosScreen(
                            pedidos = pedidos,
                            cargando = carga.cargando,
                            onNuevoPedido = { pantalla = Pantalla.NUEVO_PEDIDO },
                            onAvanzarEstado = viewModel::avanzarEstado
                        )

                        Pantalla.NUEVO_PEDIDO -> NuevoPedidoScreen(
                            clientes = clientes,
                            menu = menu,
                            cargando = carga.cargando,
                            onConfirmar = { cliente, cantidades, notas, limpiar ->
                                viewModel.confirmarPedido(cliente, cantidades, notas) {
                                    limpiar()
                                    pantalla = Pantalla.PEDIDOS
                                }
                            }
                        )
                    }
                }
            }

            // barra de progreso encima del contenido mientras carga.cargando sea true
            AnimatedVisibility(
                visible = datosListos && carga.cargando,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                BarraProgreso(carga)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    pantalla: Pantalla,
    habilitado: Boolean,
    onNavegar: (Pantalla) -> Unit,
    onVolver: () -> Unit,
    onGenerarResumen: () -> Unit
) {
    var expandido by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(if (pantalla == Pantalla.INICIO) "PizzeriaApp" else pantalla.titulo) },
        navigationIcon = {
            if (pantalla != Pantalla.INICIO) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        actions = {
            Box {
                IconButton(onClick = { expandido = true }, enabled = habilitado) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Menú")
                }
                // una opción por pantalla y al final generar resumen
                DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                    Pantalla.entries.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.titulo) },
                            leadingIcon = { Icon(p.icono, contentDescription = null) },
                            onClick = {
                                expandido = false
                                onNavegar(p)
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Generar resumen") },
                        leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                        onClick = {
                            expandido = false
                            onGenerarResumen()
                        }
                    )
                }
            }
        }
    )
}

// indicador circular, mensaje y barra lineal con el avance de la operación
@Composable
fun BarraProgreso(carga: EstadoCarga) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(carga.mensaje)
                LinearProgressIndicator(
                    progress = { carga.progreso },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
        }
    }
}

// pantalla que se ve mientras se cargan los datos al abrir la app
@Composable
fun PantallaCarga(carga: EstadoCarga) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text("Cargando datos...")
        Text(carga.mensaje)
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { carga.progreso }, modifier = Modifier.width(200.dp))
    }
}
