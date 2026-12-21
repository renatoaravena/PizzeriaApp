package com.pizzeria.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pizzeria.data.logic.STOCK_BAJO
import com.pizzeria.data.logic.calcularTotalPedido
import com.pizzeria.data.logic.errorEntrega
import com.pizzeria.data.logic.momentoRecordatorio
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Pizza
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Tamano
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDateTime
import java.time.LocalTime

// cantidades por clave (las pizzas por tamaño); tamanos = tamaño que se está eligiendo en cada pizza
data class FormularioPedido(
    val clienteId: Int? = null,
    val cantidades: Map<String, Int> = emptyMap(),
    val tamanos: Map<String, Tamano> = emptyMap(),
    val notas: String = "",
    val tipoEntrega: TipoEntrega? = null,
    val horario: LocalTime? = null,
    val indicaciones: String = ""
) {
    fun tamanoDe(pizza: String): Tamano = tamanos[pizza] ?: Tamano.MEDIANA
}

data class ValidacionPedido(
    val clienteElegido: Boolean,
    val cantidadProductos: Int,
    val tipoEntrega: TipoEntrega?,
    val errorNotas: String?,
    val errorEntrega: String?,
    val faltantes: List<String>,
    val totales: TotalesUi?,
    val resumen: List<String>
) {
    val esValida: Boolean
        get() = clienteElegido && cantidadProductos > 0 && errorNotas == null && errorEntrega == null && faltantes.isEmpty()
}

class NuevoPedidoViewModel(
    private val repo: PizzeriaRepository,
    private val tareas: TareasSegundoPlano,
    private val reloj: () -> LocalDateTime = LocalDateTime::now
) : BaseViewModel() {

    val clientes: StateFlow<List<ClienteUi>> = repo.observar {
        obtenerClientes().sortedBy { it.nombre }.map { it.aUi(emptyList()) }
    }

    val menu: StateFlow<List<ProductoUi>> = repo.observar { obtenerMenu().map { it.aUi() } }

    var formulario by mutableStateOf(FormularioPedido())
        private set

    // id del pedido recién confirmado, la Activity lo usa para abrir el detalle
    var pedidoConfirmado by mutableStateOf<Int?>(null)
        private set

    // al elegir cliente se sugiere su tipo de entrega
    fun elegirCliente(id: Int) {
        val cliente = repo.buscarCliente(id) ?: return
        formulario = formulario.copy(clienteId = id, tipoEntrega = PreferenciaEntrega.para(cliente).tipo)
    }

    fun elegirTamano(pizza: String, tamano: Tamano) {
        formulario = formulario.copy(tamanos = formulario.tamanos + (pizza to tamano))
    }

    fun cambiarCantidad(clave: String, cantidad: Int) {
        val cantidades = formulario.cantidades.toMutableMap()
        val valor = cantidad.coerceIn(0, MAX_UNIDADES)
        if (valor == 0) cantidades.remove(clave) else cantidades[clave] = valor
        formulario = formulario.copy(cantidades = cantidades)
    }

    fun editarNotas(notas: String) {
        formulario = formulario.copy(notas = notas)
    }

    fun elegirEntrega(tipo: TipoEntrega) {
        formulario = formulario.copy(tipoEntrega = tipo)
    }

    fun elegirHorario(horario: LocalTime?) {
        formulario = formulario.copy(horario = horario)
    }

    fun editarIndicaciones(texto: String) {
        formulario = formulario.copy(indicaciones = texto)
    }

    private fun entregaDe(formulario: FormularioPedido, cliente: Cliente?): PreferenciaEntrega? {
        cliente ?: return null
        val tipo = formulario.tipoEntrega ?: PreferenciaEntrega.para(cliente).tipo
        return PreferenciaEntrega(tipo, formulario.horario, formulario.indicaciones.ifBlank { null })
    }

    // se recalcula con cada cambio del formulario: errores, stock y totales en tiempo real
    val validacion: ValidacionPedido
        get() {
            val formulario = formulario
            val cliente = formulario.clienteId?.let(repo::buscarCliente)
            val productos = productosDe(formulario)
            val entrega = entregaDe(formulario, cliente)
            return ValidacionPedido(
                clienteElegido = cliente != null,
                cantidadProductos = productos.size,
                tipoEntrega = entrega?.tipo,
                errorNotas = if (formulario.notas.length > MAX_NOTAS) "Máximo $MAX_NOTAS caracteres" else null,
                errorEntrega = if (cliente != null && entrega != null) errorEntrega(cliente, entrega, reloj()) else null,
                faltantes = repo.verificarStock(productos).filterNot { it.suficiente }.map { "${it.nombre}: faltan ${it.falta}" },
                totales = productos.takeIf { it.isNotEmpty() }?.let { calcularTotalPedido(it, reloj().toLocalDate()).aUi() },
                resumen = productos.groupingBy { it.nombreCompleto }.eachCount().map { (nombre, cantidad) -> "$cantidad x $nombre" }
            )
        }

    fun confirmarPedido() {
        val formulario = formulario
        if (!validacion.esValida) return
        val cliente = formulario.clienteId?.let(repo::buscarCliente) ?: return
        val entrega = entregaDe(formulario, cliente) ?: return
        val productos = productosDe(formulario)
        val stockBajoAntes = repo.resumenActual().ingredientesBajoStock.toSet()
        ejecutar {
            when (val resultado = repo.confirmarPedido(cliente, productos, formulario.notas, entrega)) {
                is Resultado.Exito -> {
                    val pedido = resultado.valor.pedido
                    if (pedido.estado == EstadoPedido.EN_CAMINO) tareas.seguirEntrega(pedido.id) else tareas.avisarEstado(pedido.id)
                    tareas.programarRecordatorios(pedido.id, momentoRecordatorio(pedido.entrega, reloj()))
                    avisarStockBajo(stockBajoAntes)
                    this.formulario = FormularioPedido()
                    pedidoConfirmado = pedido.id
                }
                is Resultado.Error -> mostrarMensaje(resultado.mensaje)
            }
        }
    }

    // solo avisa los ingredientes que este pedido dejó bajo el mínimo
    private fun avisarStockBajo(antes: Set<String>) {
        val inventario = repo.obtenerInventario()
        val nuevos = inventario.filter { (nombre, cantidad) -> cantidad <= STOCK_BAJO && nombre !in antes }
        if (nuevos.isNotEmpty()) tareas.alertarStockBajo(nuevos.map { (nombre, cantidad) -> "$nombre ($cantidad)" })
    }

    fun navegacionRealizada() {
        pedidoConfirmado = null
    }

    // el repositorio recibe un elemento por unidad (2 Pepperoni = 2 elementos)
    private fun productosDe(formulario: FormularioPedido): List<Producto> {
        val menu = repo.obtenerMenu()
        return formulario.cantidades.flatMap { (clave, cantidad) ->
            val nombre = clave.substringBefore('|')
            val base = menu.find { it.nombre == nombre } ?: return@flatMap emptyList()
            val producto = if (base is Pizza) {
                val tamano = Tamano.entries.find { it.name == clave.substringAfter('|', "") } ?: Tamano.MEDIANA
                base.conTamano(tamano)
            } else {
                base
            }
            List(cantidad) { producto }
        }
    }

    companion object {
        const val MAX_UNIDADES = 20
        const val MAX_NOTAS = 120
    }
}
