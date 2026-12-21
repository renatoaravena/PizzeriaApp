package com.pizzeria.app.viewmodel

import com.pizzeria.data.logic.PERIODO_PROMOCION
import com.pizzeria.data.logic.TASA_PROMOCION
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.repository.AutenticacionRepository
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.formatearFecha
import com.pizzeria.utils.formatearPorcentaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class FiltroHistorial(val descripcion: String, val estado: EstadoPedido?) {
    TODOS("Todos", null),
    ENTREGADOS("Entregados", EstadoPedido.ENTREGADO),
    CANCELADOS("Cancelados", EstadoPedido.CANCELADO)
}

// pedido con los eventos que puede ver el cliente (sin las notas internas del local)
data class SeguimientoUi(val pedido: PedidoUi, val eventos: List<ActividadUi>)

// Lo que ve un cliente conectado: sus pedidos en curso, su historial y las promociones
class PortalClienteViewModel(
    private val repo: PizzeriaRepository,
    private val auth: AutenticacionRepository
) : BaseViewModel() {

    private val sesion = auth.sesion.value
    private val clienteId = sesion?.clienteId ?: -1

    val nombre: String = sesion?.nombre ?: ""

    val cliente: StateFlow<ClienteUi?> = repo.observar { buscarCliente(clienteId)?.aUi(pedidosDeCliente(clienteId)) }

    val activos: StateFlow<List<SeguimientoUi>> = repo.observar {
        pedidosDeCliente(clienteId).filter { it.estaActivo }.sortedByDescending { it.id }.map { seguimiento(it) }
    }

    private val _filtroHistorial = MutableStateFlow(FiltroHistorial.TODOS)
    val filtroHistorial: StateFlow<FiltroHistorial> = _filtroHistorial.asStateFlow()

    val historial: StateFlow<List<SeguimientoUi>> = repo.observar(filtroHistorial) { f ->
        pedidosDeCliente(clienteId)
            .filter { !it.estaActivo && (f.estado == null || it.estado == f.estado) }
            .sortedByDescending { it.id }
            .map { seguimiento(it) }
    }

    val promocion: StateFlow<String?> = repo.observar {
        if (resumenActual().promocionVigente) {
            "${formatearPorcentaje(TASA_PROMOCION)} de descuento en pizzas y bebidas hasta el ${formatearFecha(PERIODO_PROMOCION.endInclusive)}"
        } else {
            null
        }
    }

    private fun PizzeriaRepository.seguimiento(pedido: Pedido) = SeguimientoUi(
        pedido.aUi(),
        actividadesDePedido(pedido.id).filter { it.tipo != TipoActividad.NOTA }.sortedByDescending { it.id }.map { it.aUi() }
    )

    fun cambiarFiltro(nuevo: FiltroHistorial) {
        _filtroHistorial.value = nuevo
    }

    fun cerrarSesion() {
        repo.registrarActividad(TipoActividad.SESION, "Cierre de sesión de $nombre")
        auth.cerrarSesion()
    }
}
