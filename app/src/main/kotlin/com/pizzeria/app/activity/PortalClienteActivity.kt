package com.pizzeria.app.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.AccionBarra
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.PortalClienteScreen
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.PortalClienteViewModel
import com.pizzeria.data.model.Rol

// Portal del cliente: estado de sus pedidos en tiempo real, historial y promociones
class PortalClienteActivity : ComponentActivity() {

    private val viewModel: PortalClienteViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.CLIENTE)) return

        mostrarContenido {
            val cliente by viewModel.cliente.collectAsStateWithLifecycle()
            val promocion by viewModel.promocion.collectAsStateWithLifecycle()
            val activos by viewModel.activos.collectAsStateWithLifecycle()
            val historial by viewModel.historial.collectAsStateWithLifecycle()
            val filtro by viewModel.filtroHistorial.collectAsStateWithLifecycle()

            PantallaPizzeria(
                titulo = "Mis pedidos",
                onVolver = null,
                acciones = { AccionBarra("Salir", ::cerrarSesion) }
            ) {
                PortalClienteScreen(
                    nombre = viewModel.nombre,
                    cliente = cliente,
                    promocion = promocion,
                    activos = activos,
                    historial = historial,
                    filtro = filtro,
                    onFiltro = viewModel::cambiarFiltro
                )
            }
        }
    }

    private fun cerrarSesion() {
        viewModel.cerrarSesion()
        irAlIngreso()
    }
}
