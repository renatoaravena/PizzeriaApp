package com.pizzeria.app.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.DetallePedidoScreen
import com.pizzeria.app.util.abrir
import com.pizzeria.app.util.compartirTexto
import com.pizzeria.app.util.llamar
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.PedidosViewModel
import com.pizzeria.data.model.Rol

// Detalle de un pedido. Se abre desde el listado (intent explícito), desde una notificación
// o desde un enlace externo pizzeria://pedido/{id} (intent-filter del manifest)
class DetallePedidoActivity : ComponentActivity() {

    private val viewModel: PedidosViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pedidoId = leerPedidoId(intent)
        when (sesionActual?.rol) {
            Rol.PERSONAL -> Unit
            // el cliente ve sus pedidos en el portal
            Rol.CLIENTE -> {
                startActivity(Intent(this, PortalClienteActivity::class.java))
                finish()
                return
            }
            // sin sesión se pide ingresar y luego se vuelve a este pedido
            null -> {
                irAlIngreso(pedidoId.takeIf { it > 0 })
                return
            }
        }
        viewModel.seleccionar(pedidoId)

        mostrarContenido {
            val pedido by viewModel.detalle.collectAsStateWithLifecycle()
            val historial by viewModel.historial.collectAsStateWithLifecycle()
            val cargando by viewModel.cargando.collectAsStateWithLifecycle()
            val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

            LaunchedEffect(viewModel.pedidoEliminado) {
                if (viewModel.pedidoEliminado) volver()
            }

            PantallaPizzeria(
                titulo = "Pedido N°$pedidoId",
                onVolver = ::volver,
                cargando = cargando,
                mensaje = mensaje,
                onMensajeMostrado = viewModel::mensajeMostrado
            ) {
                DetallePedidoScreen(
                    pedidoId = pedidoId,
                    pedido = pedido,
                    historial = historial,
                    cargando = cargando,
                    onAvanzar = { viewModel.avanzarEstado(pedidoId) },
                    onCancelar = { viewModel.cancelar(pedidoId) },
                    onEliminar = { viewModel.eliminar(pedidoId) },
                    onActualizar = { notas, tipo, horario, indicaciones ->
                        viewModel.actualizar(pedidoId, notas, tipo, horario, indicaciones)
                    },
                    onAgregarNota = { viewModel.agregarNota(pedidoId, it) },
                    onEditarNota = viewModel::editarNota,
                    onEliminarNota = viewModel::eliminarNota,
                    onCompartir = { compartirTexto("Pedido N°$pedidoId", it) },
                    onLlamar = { llamar(it) }
                )
            }
        }
    }

    // si se abrió desde un enlace o notificación no hay pantalla anterior, entonces se va al inicio
    private fun volver() {
        if (isTaskRoot) abrir(MainActivity::class.java)
        finish()
    }

    companion object {
        private const val EXTRA_PEDIDO_ID = "pedido_id"

        fun crearIntent(context: Context, pedidoId: Int): Intent =
            Intent(context, DetallePedidoActivity::class.java).putExtra(EXTRA_PEDIDO_ID, pedidoId)

        fun leerPedidoId(intent: Intent): Int =
            intent.data?.lastPathSegment?.toIntOrNull() ?: intent.getIntExtra(EXTRA_PEDIDO_ID, -1)
    }
}
