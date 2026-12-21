package com.pizzeria.app.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pizzeria.app.PizzeriaApplication

// Entrega a cada ViewModel los repositorios compartidos de la aplicación
object AppViewModelProvider {

    val Factory = viewModelFactory {
        initializer { AccesoViewModel(app().autenticacion, app().repositorio, app().tareas) }
        initializer { MainViewModel(app().repositorio, app().autenticacion) }
        initializer { NuevoPedidoViewModel(app().repositorio, app().tareas) }
        initializer { ClientesViewModel(app().repositorio) }
        initializer { ConsultaViewModel(app().repositorio) }
        initializer { PedidosViewModel(app().repositorio, app().tareas) }
        initializer { RepartidoresViewModel(app().repositorio) }
        initializer { ActividadViewModel(app().repositorio) }
        initializer { PortalClienteViewModel(app().repositorio, app().autenticacion) }
    }

    private fun CreationExtras.app() = this[APPLICATION_KEY] as PizzeriaApplication
}
