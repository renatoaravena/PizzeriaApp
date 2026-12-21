package com.pizzeria.app.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.AccionBarra
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.InicioScreen
import com.pizzeria.app.util.abrir
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.MainViewModel
import com.pizzeria.data.model.Rol

// Panel del personal: resumen y botones que abren las demás Activities con intents explícitos
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.PERSONAL)) return

        mostrarContenido {
            val resumen by viewModel.resumen.collectAsStateWithLifecycle()
            PantallaPizzeria(
                titulo = "PizzeriaApp",
                onVolver = null,
                acciones = { AccionBarra("Salir", ::cerrarSesion) }
            ) {
                InicioScreen(
                    nombreUsuario = viewModel.nombreUsuario,
                    resumen = resumen,
                    onNuevoPedido = { abrir(NuevoPedidoActivity::class.java) },
                    onPedidos = { abrir(PedidosActivity::class.java) },
                    onClientes = { abrir(ClientesActivity::class.java) },
                    onRepartidores = { abrir(RepartidoresActivity::class.java) },
                    onProductos = { abrir(ProductosActivity::class.java) },
                    onActividad = { abrir(ActividadActivity::class.java) }
                )
            }
        }
    }

    private fun cerrarSesion() {
        viewModel.cerrarSesion()
        irAlIngreso()
    }
}
