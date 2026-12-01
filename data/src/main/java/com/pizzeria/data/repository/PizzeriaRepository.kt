package com.pizzeria.data.repository

import com.pizzeria.data.logic.EstadoIngrediente
import com.pizzeria.data.logic.STOCK_BAJO
import com.pizzeria.data.logic.calcularIngredientesDelPedido
import com.pizzeria.data.logic.hayPromocion
import com.pizzeria.data.logic.prepararLote
import com.pizzeria.data.logic.reabastecer
import com.pizzeria.data.logic.registrarClienteSinDuplicar
import com.pizzeria.data.logic.registrarProductoSinDuplicar
import com.pizzeria.data.logic.verificarDisponibilidad
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Repartidor
import com.pizzeria.utils.Resultado
import com.pizzeria.utils.ejecutarSeguro
import com.pizzeria.utils.errorCorreo
import com.pizzeria.utils.errorNombre
import com.pizzeria.utils.errorTelefono
import com.pizzeria.utils.formatearTelefono
import kotlinx.coroutines.delay

// Guarda los datos en memoria. Los delay() simulan que la carga demora,
// así se alcanza a ver la barra de progreso en la app.
class PizzeriaRepository(private val retardoMs: Long = 700L) {

    private val inventario = linkedMapOf<String, Int>()
    private val menu = mutableListOf<Producto>()
    private val repartidores = mutableListOf<Repartidor>()
    private val clientes = mutableListOf<Cliente>()
    private val pedidos = mutableListOf<Pedido>()
    private var siguienteIdPedido = 1001

    // se devuelven copias para que la UI no pueda modificar las listas
    fun obtenerMenu(): List<Producto> = menu.toList()
    fun obtenerInventario(): Map<String, Int> = inventario.toMap()
    fun obtenerClientes(): List<Cliente> = clientes.toList()
    fun obtenerRepartidores(): List<Repartidor> = repartidores.toList()
    fun obtenerPedidos(): List<Pedido> = pedidos.toList()

    private suspend fun simularAcceso(factor: Double = 1.0) = delay((retardoMs * factor).toLong())

    suspend fun cargarMenuEInventario() {
        simularAcceso()
        if (menu.isEmpty()) DatosIniciales.menu().forEach { registrarProductoSinDuplicar(menu, it) }
        if (inventario.isEmpty()) inventario.putAll(DatosIniciales.inventario())
    }

    suspend fun cargarClientesYRepartidores() {
        simularAcceso()
        if (repartidores.isEmpty()) repartidores += DatosIniciales.repartidores()
        if (clientes.isEmpty()) DatosIniciales.clientes().forEach { registrarClienteSinDuplicar(clientes, it) }
    }

    suspend fun cargarPedidos() {
        simularAcceso()
        if (pedidos.isEmpty() && menu.isNotEmpty() && clientes.isNotEmpty()) {
            pedidos += DatosIniciales.pedidos(menu, clientes, repartidores)
            siguienteIdPedido = pedidos.maxOf { it.id } + 1
        }
    }

    suspend fun contarRegistros(): Pair<Int, Int> {
        simularAcceso(0.6)
        return clientes.size to pedidos.size
    }

    suspend fun calcularVentas(): Double {
        simularAcceso(0.6)
        return pedidos.sumOf { it.calcularTotal().total }
    }

    suspend fun generarResumen(): ResumenPizzeria {
        simularAcceso(0.6)
        return resumenActual()
    }

    // igual que generarResumen pero sin el delay
    fun resumenActual(): ResumenPizzeria = ResumenPizzeria(
        totalClientes = clientes.size,
        totalPedidos = pedidos.size,
        ultimoCliente = clientes.lastOrNull()?.nombre,
        totalVendido = pedidos.sumOf { it.calcularTotal().total },
        pedidosPendientes = pedidos.count { !it.estaCompletado },
        pedidosCompletados = pedidos.count { it.estaCompletado },
        repartidoresDisponibles = repartidores.count { it.disponible },
        ingredientesBajoStock = inventario.filterValues { it <= STOCK_BAJO }.keys.toList(),
        promocionVigente = hayPromocion()
    )

    suspend fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String): Resultado<RegistroCliente> {
        val errores = listOfNotNull(errorNombre(nombre), errorTelefono(telefono), errorCorreo(correo))
        if (errores.isNotEmpty()) return Resultado.Error(errores.joinToString(" "))

        simularAcceso()
        val nuevo = Cliente(
            nombre = nombre.trim(),
            telefono = formatearTelefono(telefono)!!,
            correo = correo.trim().lowercase(),
            direccion = direccion.trim().ifEmpty { Cliente.DIRECCION_RETIRO }
        )
        val (cliente, esNuevo) = registrarClienteSinDuplicar(clientes, nuevo)
        return Resultado.Exito(RegistroCliente(cliente, esNuevo))
    }

    // se llama antes de confirmar para no aceptar pedidos sin stock
    suspend fun verificarStock(productos: List<Producto>): List<EstadoIngrediente> {
        simularAcceso()
        return verificarDisponibilidad(inventario, calcularIngredientesDelPedido(productos))
    }

    suspend fun confirmarPedido(cliente: Cliente, productos: List<Producto>, notas: String?): Resultado<PedidoConfirmado> {
        simularAcceso()
        val pedido = Pedido(siguienteIdPedido, cliente, productos, notas?.trim()?.takeIf { it.isNotEmpty() })

        return ejecutarSeguro {
            pedido.calcularTotal()   // valida que el costo del pedido sea correcto (require)

            val faltantes = verificarDisponibilidad(inventario, calcularIngredientesDelPedido(productos)).filterNot { it.suficiente }
            check(faltantes.isEmpty()) {
                "No hay ingredientes suficientes: " + faltantes.joinToString { "${it.nombre} (faltan ${it.falta})" }
            }

            pedido.productosAgrupados().forEach { (producto, cantidad) ->
                prepararLote(inventario, producto.ingredientes, cantidad)   // descuenta del inventario
            }

            val mensajeEntrega = asignarEntrega(pedido)
            pedidos += pedido
            siguienteIdPedido++
            PedidoConfirmado(pedido, mensajeEntrega)
        }
    }

    // retiro en local queda Listo, despacho va al repartidor disponible más cercano
    private fun asignarEntrega(pedido: Pedido): String {
        if (pedido.cliente.esRetiroEnLocal) {
            pedido.cambiarEstado(EstadoPedido.LISTO)
            return "El cliente retira en el local. Pedido listo."
        }
        val masCercano = repartidores.sortedBy { it.distanciaKm }.find { it.disponible }
            ?: return "No hay repartidores disponibles. El pedido queda en preparación."
        return masCercano.entregarPedido(pedido)
    }

    // En preparación -> Listo o En camino -> Entregado
    suspend fun avanzarEstado(pedidoId: Int): Resultado<String> {
        simularAcceso(0.6)
        val pedido = pedidos.find { it.id == pedidoId } ?: return Resultado.Error("No existe el pedido N°$pedidoId.")

        return when (pedido.estado) {
            EstadoPedido.EN_PREPARACION -> {
                val mensaje = asignarEntrega(pedido)
                if (pedido.estado == EstadoPedido.EN_PREPARACION) Resultado.Error(mensaje) else Resultado.Exito(mensaje)
            }
            EstadoPedido.LISTO -> {
                pedido.cambiarEstado(EstadoPedido.ENTREGADO)
                Resultado.Exito("Pedido N°${pedido.id} retirado por ${pedido.cliente.nombre}.")
            }
            EstadoPedido.EN_CAMINO -> {
                val repartidor = pedido.repartidor
                if (repartidor != null) repartidor.finalizarEntrega(pedido) else pedido.cambiarEstado(EstadoPedido.ENTREGADO)
                Resultado.Exito("Pedido N°${pedido.id} entregado. ${repartidor?.nombre ?: "El repartidor"} vuelve a estar disponible.")
            }
            EstadoPedido.ENTREGADO -> Resultado.Error("El pedido N°${pedido.id} ya fue entregado.")
        }
    }

    suspend fun reabastecerIngrediente(ingrediente: String, cantidad: Int): Resultado<Int> {
        simularAcceso(0.6)
        return ejecutarSeguro {
            reabastecer(inventario, ingrediente, cantidad)
            inventario.getValue(ingrediente)
        }
    }
}
