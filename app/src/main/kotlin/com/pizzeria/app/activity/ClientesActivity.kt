package com.pizzeria.app.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.ClientesScreen
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.ClientesViewModel
import com.pizzeria.data.model.Rol

class ClientesActivity : ComponentActivity() {

    private val viewModel: ClientesViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.PERSONAL)) return

        mostrarContenido {
            val clientes by viewModel.clientes.collectAsStateWithLifecycle()
            val total by viewModel.totalClientes.collectAsStateWithLifecycle()
            val filtro by viewModel.filtro.collectAsStateWithLifecycle()
            val cargando by viewModel.cargando.collectAsStateWithLifecycle()
            val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

            PantallaPizzeria(
                titulo = "Clientes",
                onVolver = ::finish,
                cargando = cargando,
                mensaje = mensaje,
                onMensajeMostrado = viewModel::mensajeMostrado
            ) {
                ClientesScreen(
                    formulario = viewModel.formulario,
                    clientes = clientes,
                    total = total,
                    filtro = filtro,
                    cargando = cargando,
                    onCambio = viewModel::editar,
                    onGuardar = viewModel::guardar,
                    onCancelarEdicion = viewModel::cancelarEdicion,
                    onEditar = viewModel::empezarEdicion,
                    onEliminar = viewModel::eliminar,
                    onFiltro = viewModel::cambiarFiltro
                )
            }
        }
    }
}
