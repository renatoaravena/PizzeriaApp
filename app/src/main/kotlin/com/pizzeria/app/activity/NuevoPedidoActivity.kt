package com.pizzeria.app.activity

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.NuevoPedidoScreen
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.NuevoPedidoViewModel
import com.pizzeria.data.model.Rol

// Formulario de pedido. Al confirmar abre el detalle del pedido nuevo
class NuevoPedidoActivity : ComponentActivity() {

    private val viewModel: NuevoPedidoViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.PERSONAL)) return

        mostrarContenido {
            val clientes by viewModel.clientes.collectAsStateWithLifecycle()
            val menu by viewModel.menu.collectAsStateWithLifecycle()
            val cargando by viewModel.cargando.collectAsStateWithLifecycle()
            val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

            LaunchedEffect(viewModel.pedidoConfirmado) {
                val id = viewModel.pedidoConfirmado ?: return@LaunchedEffect
                Toast.makeText(this@NuevoPedidoActivity, "Pedido N°$id confirmado", Toast.LENGTH_SHORT).show()
                startActivity(DetallePedidoActivity.crearIntent(this@NuevoPedidoActivity, id))
                viewModel.navegacionRealizada()
                finish()
            }

            PantallaPizzeria(
                titulo = "Nuevo pedido",
                onVolver = ::finish,
                cargando = cargando,
                mensaje = mensaje,
                onMensajeMostrado = viewModel::mensajeMostrado
            ) {
                NuevoPedidoScreen(
                    clientes = clientes,
                    menu = menu,
                    formulario = viewModel.formulario,
                    validacion = viewModel.validacion,
                    cargando = cargando,
                    onElegirCliente = viewModel::elegirCliente,
                    onTamano = viewModel::elegirTamano,
                    onCantidad = viewModel::cambiarCantidad,
                    onNotas = viewModel::editarNotas,
                    onEntrega = viewModel::elegirEntrega,
                    onHorario = viewModel::elegirHorario,
                    onIndicaciones = viewModel::editarIndicaciones,
                    onConfirmar = viewModel::confirmarPedido
                )
            }
        }
    }
}
