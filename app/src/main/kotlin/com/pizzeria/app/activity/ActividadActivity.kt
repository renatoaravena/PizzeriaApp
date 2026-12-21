package com.pizzeria.app.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.AccionBarra
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.ActividadScreen
import com.pizzeria.app.util.compartirTexto
import com.pizzeria.app.viewmodel.ActividadViewModel
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.data.model.Rol

// Registro de todo lo que ocurre en la pizzería, con filtros y exportación
class ActividadActivity : ComponentActivity() {

    private val viewModel: ActividadViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.PERSONAL)) return

        mostrarContenido {
            val actividades by viewModel.actividades.collectAsStateWithLifecycle()
            val total by viewModel.total.collectAsStateWithLifecycle()
            val filtro by viewModel.filtro.collectAsStateWithLifecycle()

            PantallaPizzeria(
                titulo = "Registro de eventos",
                onVolver = ::finish,
                acciones = { AccionBarra("Exportar") { compartirTexto("Registro de eventos", viewModel.exportar()) } }
            ) {
                ActividadScreen(
                    actividades = actividades,
                    total = total,
                    filtro = filtro,
                    onFiltro = viewModel::cambiarFiltro,
                    onLimpiar = viewModel::limpiarFiltros,
                    onVerPedido = { startActivity(DetallePedidoActivity.crearIntent(this, it)) }
                )
            }
        }
    }
}
