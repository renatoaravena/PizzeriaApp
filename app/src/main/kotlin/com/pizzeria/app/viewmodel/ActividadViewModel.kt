package com.pizzeria.app.viewmodel

import com.pizzeria.data.logic.FiltroActividad
import com.pizzeria.data.logic.filtrarActividades
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.formatearFechaHora
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDateTime

// Registro de eventos: todo lo que pasa en el sistema, con filtros combinables
class ActividadViewModel(
    private val repo: PizzeriaRepository,
    private val reloj: () -> LocalDateTime = LocalDateTime::now
) : BaseViewModel() {

    private val _filtro = MutableStateFlow(FiltroActividad())
    val filtro: StateFlow<FiltroActividad> = _filtro.asStateFlow()

    val actividades: StateFlow<List<ActividadUi>> = repo.observar(filtro) { f ->
        filtrarActividades(obtenerActividades(), f, reloj().toLocalDate()).map { it.aUi() }
    }

    val total: StateFlow<Int> = repo.observar { obtenerActividades().size }

    fun cambiarFiltro(nuevo: FiltroActividad) {
        _filtro.value = nuevo
    }

    fun limpiarFiltros() {
        _filtro.value = FiltroActividad()
    }

    // CSV con lo que se ve en pantalla, para compartir
    fun exportar(): String {
        val filas = filtrarActividades(repo.obtenerActividades(), filtro.value, reloj().toLocalDate())
        return (listOf("fecha;tipo;autor;pedido;descripcion") + filas.map {
            listOf(formatearFechaHora(it.fechaHora), it.tipo.descripcion, it.autor, it.pedidoId?.toString() ?: "-", it.descripcion.replace(';', ','))
                .joinToString(";")
        }).joinToString("\n")
    }
}
