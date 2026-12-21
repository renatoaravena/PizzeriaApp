package com.pizzeria.app.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.ProductosScreen
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.ConsultaViewModel
import com.pizzeria.data.model.Rol

class ProductosActivity : ComponentActivity() {

    private val viewModel: ConsultaViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.PERSONAL)) return

        mostrarContenido {
            val menu by viewModel.menu.collectAsStateWithLifecycle()
            val categoria by viewModel.categoria.collectAsStateWithLifecycle()
            val inventario by viewModel.inventario.collectAsStateWithLifecycle()
            val cargando by viewModel.cargando.collectAsStateWithLifecycle()
            val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

            PantallaPizzeria(
                titulo = "Productos e inventario",
                onVolver = ::finish,
                cargando = cargando,
                mensaje = mensaje,
                onMensajeMostrado = viewModel::mensajeMostrado
            ) {
                ProductosScreen(
                    menu = menu,
                    categoria = categoria,
                    inventario = inventario,
                    cargando = cargando,
                    onCategoria = viewModel::elegirCategoria,
                    onReabastecer = viewModel::reabastecer
                )
            }
        }
    }
}
