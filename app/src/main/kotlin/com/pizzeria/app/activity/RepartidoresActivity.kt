package com.pizzeria.app.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.RepartidoresScreen
import com.pizzeria.app.util.llamar
import com.pizzeria.app.viewmodel.AppViewModelProvider
import com.pizzeria.app.viewmodel.RepartidoresViewModel
import com.pizzeria.data.model.Rol

class RepartidoresActivity : ComponentActivity() {

    private val viewModel: RepartidoresViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.PERSONAL)) return

        mostrarContenido {
            val repartidores by viewModel.repartidores.collectAsStateWithLifecycle()

            PantallaPizzeria(titulo = "Repartidores", onVolver = ::finish) {
                RepartidoresScreen(
                    repartidores = repartidores,
                    onVerPedido = { startActivity(DetallePedidoActivity.crearIntent(this, it)) },
                    onLlamar = { llamar(it) }
                )
            }
        }
    }
}
