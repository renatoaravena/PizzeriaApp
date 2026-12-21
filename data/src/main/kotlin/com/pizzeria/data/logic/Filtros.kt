package com.pizzeria.data.logic

import com.pizzeria.data.model.Actividad
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.model.TipoEntrega
import java.text.Normalizer
import java.time.LocalDate

enum class OrdenPedidos(val descripcion: String) {
    RECIENTES("Más recientes"),
    ANTIGUOS("Más antiguos"),
    MAYOR_TOTAL("Mayor total"),
    CLIENTE("Cliente A-Z")
}

enum class OrdenClientes(val descripcion: String) {
    NOMBRE("Nombre A-Z"),
    NOMBRE_DESC("Nombre Z-A"),
    RECIENTES("Más recientes"),
    MAS_PEDIDOS("Más pedidos")
}

enum class Periodo(val descripcion: String, val diasAtras: Long?) {
    HOY("Hoy", 0),
    SEMANA("7 días", 6),
    MES("30 días", 29),
    TODO("Todo", null)
}

data class FiltroPedidos(
    val estado: EstadoPedido? = null,
    val tipoEntrega: TipoEntrega? = null,
    val texto: String = "",
    val orden: OrdenPedidos = OrdenPedidos.RECIENTES
)

data class FiltroClientes(
    val tipoEntrega: TipoEntrega? = null,
    val texto: String = "",
    val orden: OrdenClientes = OrdenClientes.NOMBRE
)

// tipos vacío = todos los tipos
data class FiltroActividad(
    val tipos: Set<TipoActividad> = emptySet(),
    val periodo: Periodo = Periodo.TODO,
    val texto: String = "",
    val recientesPrimero: Boolean = true
)

// sin tildes ni mayúsculas, para que "maria" encuentre a "María"
fun normalizar(texto: String): String =
    Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

private fun coincide(busqueda: String, vararg campos: String?): Boolean {
    val clave = normalizar(busqueda)
    return clave.isEmpty() || campos.any { it != null && normalizar(it).contains(clave) }
}

fun filtrarPedidos(pedidos: List<Pedido>, filtro: FiltroPedidos): List<Pedido> {
    val filtrados = pedidos.filter { pedido ->
        (filtro.estado == null || pedido.estado == filtro.estado) &&
                (filtro.tipoEntrega == null || pedido.entrega.tipo == filtro.tipoEntrega) &&
                coincide(filtro.texto, pedido.cliente.nombre, pedido.id.toString(), pedido.cliente.telefono)
    }
    return when (filtro.orden) {
        OrdenPedidos.RECIENTES -> filtrados.sortedByDescending { it.id }
        OrdenPedidos.ANTIGUOS -> filtrados.sortedBy { it.id }
        OrdenPedidos.MAYOR_TOTAL -> filtrados.sortedByDescending { it.calcularTotal().total }
        OrdenPedidos.CLIENTE -> filtrados.sortedWith(compareBy({ normalizar(it.cliente.nombre) }, { -it.id }))
    }
}

fun filtrarClientes(clientes: List<Cliente>, filtro: FiltroClientes, pedidosPorCliente: Map<Int, Int>): List<Cliente> {
    val filtrados = clientes.filter { cliente ->
        val tipo = if (cliente.esRetiroEnLocal) TipoEntrega.RETIRO else TipoEntrega.DOMICILIO
        (filtro.tipoEntrega == null || tipo == filtro.tipoEntrega) &&
                coincide(filtro.texto, cliente.nombre, cliente.telefono, cliente.correo, cliente.direccion)
    }
    return when (filtro.orden) {
        OrdenClientes.NOMBRE -> filtrados.sortedBy { normalizar(it.nombre) }
        OrdenClientes.NOMBRE_DESC -> filtrados.sortedByDescending { normalizar(it.nombre) }
        OrdenClientes.RECIENTES -> filtrados.sortedByDescending { it.id }
        OrdenClientes.MAS_PEDIDOS -> filtrados.sortedWith(
            compareByDescending<Cliente> { pedidosPorCliente[it.id] ?: 0 }.thenBy { normalizar(it.nombre) }
        )
    }
}

fun filtrarActividades(actividades: List<Actividad>, filtro: FiltroActividad, hoy: LocalDate): List<Actividad> {
    val desde = filtro.periodo.diasAtras?.let { hoy.minusDays(it) }
    val filtradas = actividades.filter { actividad ->
        (filtro.tipos.isEmpty() || actividad.tipo in filtro.tipos) &&
                (desde == null || !actividad.fechaHora.toLocalDate().isBefore(desde)) &&
                coincide(filtro.texto, actividad.descripcion, actividad.autor, actividad.pedidoId?.toString())
    }
    val porFecha = compareBy<Actividad>({ it.fechaHora }, { it.id })
    return filtradas.sortedWith(if (filtro.recientesPrimero) porFecha.reversed() else porFecha)
}

// cuántos registros hay de cada estado, para mostrarlo en los filtros
fun contarPorEstado(pedidos: List<Pedido>): Map<EstadoPedido, Int> =
    EstadoPedido.entries.associateWith { estado -> pedidos.count { it.estado == estado } }
