package com.pizzeria.app.viewmodel

import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.repository.AutenticacionRepository
import com.pizzeria.data.repository.PizzeriaRepository
import kotlinx.coroutines.flow.StateFlow

class MainViewModel(
    private val repo: PizzeriaRepository,
    private val auth: AutenticacionRepository
) : BaseViewModel() {

    val nombreUsuario: String = auth.sesion.value?.nombre ?: ""

    val resumen: StateFlow<ResumenUi> = repo.observar { resumenActual().aUi() }

    fun cerrarSesion() {
        repo.registrarActividad(TipoActividad.SESION, "Cierre de sesión de $nombreUsuario")
        auth.cerrarSesion()
    }
}
