package com.pizzeria.app.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.provider.exportarPedidos
import com.pizzeria.app.ui.componentes.AccionBarra
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.PedidosScreen
import com.pizzeria.app.util.abrir
import com.pizzeria.app.util.compartirTexto
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.PedidosViewModel
import com.pizzeria.data.model.Rol

class PedidosActivity : ComponentActivity() {

    private val viewModel: PedidosViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.PERSONAL)) return

        mostrarContenido {
            val pedidos by viewModel.pedidos.collectAsStateWithLifecycle()
            val filtro by viewModel.filtro.collectAsStateWithLifecycle()
            val conteo by viewModel.conteoPorEstado.collectAsStateWithLifecycle()
            val cargando by viewModel.cargando.collectAsStateWithLifecycle()
            val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

            PantallaPizzeria(
                titulo = "Pedidos",
                onVolver = ::finish,
                cargando = cargando,
                mensaje = mensaje,
                onMensajeMostrado = viewModel::mensajeMostrado,
                acciones = { AccionBarra("Exportar", ::exportar) },
                botonFlotante = {
                    ExtendedFloatingActionButton(
                        onClick = { abrir(NuevoPedidoActivity::class.java) },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("Nuevo pedido") },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                }
            ) {
                PedidosScreen(
                    pedidos = pedidos,
                    filtro = filtro,
                    conteo = conteo,
                    cargando = cargando,
                    onFiltro = viewModel::cambiarFiltro,
                    onAbrir = { startActivity(DetallePedidoActivity.crearIntent(this, it)) },
                    onAvanzar = viewModel::avanzarEstado,
                    onCancelar = viewModel::cancelar,
                    onEliminar = viewModel::eliminar
                )
            }
        }
    }

    // lee los pedidos por el Content Provider y los comparte como CSV con un intent implícito
    private fun exportar() {
        compartirTexto("Pedidos PizzeriaApp", contentResolver.exportarPedidos())
    }
}
