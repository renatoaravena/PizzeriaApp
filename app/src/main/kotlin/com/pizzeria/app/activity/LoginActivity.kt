package com.pizzeria.app.activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.AccesoScreen
import com.pizzeria.app.viewmodel.AccesoViewModel
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.PasoAcceso
import com.pizzeria.data.model.Rol
import com.pizzeria.data.model.Sesion

// Primera pantalla: ingreso y recuperación de contraseña. Según el rol abre el panel del personal o el portal del cliente
class LoginActivity : ComponentActivity() {

    private val viewModel: AccesoViewModel by viewModels { AppViewModelProvider.Factory }

    private val pedirPermiso = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.sesionActual?.let {
            entrar(it)
            return
        }
        pedirPermisoNotificaciones()

        mostrarContenido {
            val cargando by viewModel.cargando.collectAsStateWithLifecycle()
            val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

            LaunchedEffect(viewModel.sesionIniciada) {
                viewModel.sesionIniciada?.let {
                    viewModel.navegacionRealizada()
                    entrar(it)
                }
            }
            BackHandler(enabled = viewModel.paso != PasoAcceso.INGRESO) { viewModel.volverAlIngreso() }

            PantallaPizzeria(
                titulo = "Ingreso",
                onVolver = null,
                cargando = cargando,
                mensaje = mensaje,
                onMensajeMostrado = viewModel::mensajeMostrado
            ) {
                AccesoScreen(
                    paso = viewModel.paso,
                    formulario = viewModel.formulario,
                    error = viewModel.error,
                    cargando = cargando,
                    onCambio = viewModel::editar,
                    onIngresar = viewModel::iniciarSesion,
                    onIrARecuperar = viewModel::irARecuperar,
                    onSolicitarCodigo = viewModel::solicitarCodigo,
                    onRestablecer = viewModel::restablecer,
                    onVolver = viewModel::volverAlIngreso
                )
            }
        }
    }

    // el personal llega al pedido pendiente del enlace; el cliente siempre a su portal
    private fun entrar(sesion: Sesion) {
        val pendiente = intent.getIntExtra(EXTRA_PEDIDO_PENDIENTE, -1)
        val destino = when {
            sesion.rol == Rol.CLIENTE -> Intent(this, PortalClienteActivity::class.java)
            pendiente > 0 -> DetallePedidoActivity.crearIntent(this, pendiente)
            else -> Intent(this, MainActivity::class.java)
        }
        startActivity(destino)
        finish()
    }

    // desde Android 13 las notificaciones necesitan este permiso
    private fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val permiso = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permiso) != PackageManager.PERMISSION_GRANTED) {
            pedirPermiso.launch(permiso)
        }
    }

    companion object {
        private const val EXTRA_PEDIDO_PENDIENTE = "pedido_pendiente"

        fun crearIntent(context: Context, pedidoPendiente: Int? = null): Intent =
            Intent(context, LoginActivity::class.java).apply {
                pedidoPendiente?.let { putExtra(EXTRA_PEDIDO_PENDIENTE, it) }
            }
    }
}
