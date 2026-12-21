package com.pizzeria.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pizzeria.data.logic.FiltroPedidos
import com.pizzeria.data.logic.contarPorEstado
import com.pizzeria.data.logic.filtrarPedidos
import com.pizzeria.data.logic.momentoRecordatorio
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDateTime
import java.time.LocalTime

class PedidosViewModel(
    private val repo: PizzeriaRepository,
    private val tareas: TareasSegundoPlano,
    private val reloj: () -> LocalDateTime = LocalDateTime::now
) : BaseViewModel() {

    private val _filtro = MutableStateFlow(FiltroPedidos())
    val filtro: StateFlow<FiltroPedidos> = _filtro.asStateFlow()

    val pedidos: StateFlow<List<PedidoUi>> = repo.observar(filtro) { f -> filtrarPedidos(obtenerPedidos(), f).map { it.aUi() } }

    val conteoPorEstado: StateFlow<Map<EstadoPedido, Int>> = repo.observar { contarPorEstado(obtenerPedidos()) }

    private val pedidoSeleccionado = MutableStateFlow(-1)

    val detalle: StateFlow<PedidoUi?> = repo.observar(pedidoSeleccionado) { id -> buscarPedido(id)?.aUi() }

    // historial del pedido seleccionado, lo más nuevo arriba
    val historial: StateFlow<List<ActividadUi>> = repo.observar(pedidoSeleccionado) { id ->
        actividadesDePedido(id).sortedByDescending { it.id }.map { it.aUi() }
    }

    // true cuando el pedido abierto se eliminó, la Activity se cierra
    var pedidoEliminado by mutableStateOf(false)
        private set

    fun cambiarFiltro(nuevo: FiltroPedidos) {
        _filtro.value = nuevo
    }

    fun seleccionar(pedidoId: Int) {
        pedidoSeleccionado.value = pedidoId
    }

    // si el pedido sale a reparto, el Service empieza a seguirlo
    fun avanzarEstado(pedidoId: Int) = ejecutar {
        val resultado = repo.avanzarEstado(pedidoId)
        mostrarMensaje(resultado.texto())
        if (resultado is Resultado.Exito) {
            if (repo.buscarPedido(pedidoId)?.estado == EstadoPedido.EN_CAMINO) tareas.seguirEntrega(pedidoId) else tareas.avisarEstado(pedidoId)
        }
    }

    fun cancelar(pedidoId: Int) = ejecutar {
        val resultado = repo.cancelarPedido(pedidoId)
        mostrarMensaje(resultado.texto())
        if (resultado is Resultado.Exito) tareas.avisarEstado(pedidoId)
    }

    fun eliminar(pedidoId: Int) = ejecutar {
        val resultado = repo.eliminarPedido(pedidoId)
        mostrarMensaje(resultado.texto())
        if (resultado is Resultado.Exito && pedidoId == pedidoSeleccionado.value) pedidoEliminado = true
    }

    fun actualizar(pedidoId: Int, notas: String, tipo: TipoEntrega, horario: LocalTime?, indicaciones: String) = ejecutar {
        val entrega = PreferenciaEntrega(tipo, horario, indicaciones.ifBlank { null })
        val resultado = repo.actualizarPedido(pedidoId, notas, entrega)
        mostrarMensaje(resultado.texto())
        if (resultado is Resultado.Exito) tareas.programarRecordatorios(pedidoId, momentoRecordatorio(entrega, reloj()))
    }

    fun agregarNota(pedidoId: Int, texto: String) = ejecutar {
        when (val resultado = repo.agregarNota(pedidoId, texto)) {
            is Resultado.Exito -> mostrarMensaje("Nota agregada al historial")
            is Resultado.Error -> mostrarMensaje(resultado.mensaje)
        }
    }

    fun editarNota(actividadId: Int, texto: String) = ejecutar {
        when (val resultado = repo.editarNota(actividadId, texto)) {
            is Resultado.Exito -> mostrarMensaje("Nota actualizada")
            is Resultado.Error -> mostrarMensaje(resultado.mensaje)
        }
    }

    fun eliminarNota(actividadId: Int) = ejecutar {
        mostrarMensaje(repo.eliminarNota(actividadId).texto())
    }
}
