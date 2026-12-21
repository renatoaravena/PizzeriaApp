package com.pizzeria.data.repository

import com.pizzeria.data.logic.EstadoIngrediente
import com.pizzeria.data.logic.STOCK_BAJO
import com.pizzeria.data.logic.calcularIngredientesDelPedido
import com.pizzeria.data.logic.errorEntrega
import com.pizzeria.data.logic.hayPromocion
import com.pizzeria.data.logic.prepararLote
import com.pizzeria.data.logic.reabastecer
import com.pizzeria.data.logic.registrarClienteSinDuplicar
import com.pizzeria.data.logic.registrarProductoSinDuplicar
import com.pizzeria.data.logic.verificarDisponibilidad
import com.pizzeria.data.model.Actividad
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Repartidor
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.utils.Resultado
import com.pizzeria.utils.ejecutarSeguro
import com.pizzeria.utils.errorCorreo
import com.pizzeria.utils.errorNombre
import com.pizzeria.utils.errorTelefono
import com.pizzeria.utils.formatearHora
import com.pizzeria.utils.formatearTelefono
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDateTime

const val MAX_PREFERENCIAS = 120
const val MAX_NOTA = 200

// Datos en memoria. Lo usan las pantallas, el Service, los Workers, el Content Provider y el Receiver,
// por eso cada acceso pasa por un bloqueo. El delay() simula el tiempo de respuesta.
class PizzeriaRepositoryMemoria(
    private val retardoMs: Long = 300L,
    private val reloj: () -> LocalDateTime = LocalDateTime::now
) : PizzeriaRepository {

    private val bloqueo = Any()
    private val inventario = linkedMapOf<String, Int>()
    private val menu = mutableListOf<Producto>()
    private val repartidores = mutableListOf<Repartidor>()
    private val clientes = mutableListOf<Cliente>()
    private val pedidos = mutableListOf<Pedido>()
    private val actividades = mutableListOf<Actividad>()
    private var siguienteIdPedido = 1001
    private var siguienteIdCliente = 1
    private var siguienteIdActividad = 1
    private var ultimaSincronizacion: LocalDateTime? = null

    @Volatile
    private var operador: String = DatosIniciales.AUTOR_SISTEMA

    private val _version = MutableStateFlow(0)
    override val version: StateFlow<Int> = _version.asStateFlow()

    init {
        DatosIniciales.menu().forEach { registrarProductoSinDuplicar(menu, it) }
        inventario.putAll(DatosIniciales.inventario())
        repartidores += DatosIniciales.repartidores()
        DatosIniciales.clientes().forEach { registrarClienteSinDuplicar(clientes, it) }
        pedidos += DatosIniciales.pedidos(menu, clientes, repartidores)
        actividades += DatosIniciales.actividades(pedidos)
        siguienteIdPedido = pedidos.maxOf { it.id } + 1
        siguienteIdCliente = clientes.maxOf { it.id } + 1
        siguienteIdActividad = actividades.size + 1
    }

    private inline fun <T> leer(bloque: () -> T): T = synchronized(bloqueo, bloque)

    private inline fun <T> modificar(bloque: () -> T): T {
        val resultado = synchronized(bloqueo, bloque)
        _version.update { it + 1 }
        return resultado
    }

    private suspend fun simularAcceso(factor: Double = 1.0) = delay((retardoMs * factor).toLong())

    // se llama siempre dentro de modificar()
    private fun anotar(
        tipo: TipoActividad,
        descripcion: String,
        pedidoId: Int? = null,
        clienteId: Int? = null,
        autor: String = operador
    ): Actividad {
        val actividad = Actividad(siguienteIdActividad++, reloj(), tipo, descripcion, autor, pedidoId, clienteId)
        actividades += actividad
        return actividad
    }

    override fun obtenerMenu(): List<Producto> = leer { menu.toList() }
    override fun obtenerInventario(): Map<String, Int> = leer { inventario.toMap() }
    override fun obtenerClientes(): List<Cliente> = leer { clientes.toList() }
    override fun buscarCliente(id: Int): Cliente? = leer { clientes.find { it.id == id } }
    override fun obtenerRepartidores(): List<Repartidor> = leer { repartidores.toList() }
    override fun obtenerPedidos(): List<Pedido> = leer { pedidos.toList() }
    override fun buscarPedido(id: Int): Pedido? = leer { pedidos.find { it.id == id } }
    override fun pedidosDeCliente(clienteId: Int): List<Pedido> = leer { pedidos.filter { it.cliente.id == clienteId } }
    override fun obtenerActividades(): List<Actividad> = leer { actividades.toList() }
    override fun actividadesDePedido(pedidoId: Int): List<Actividad> = leer { actividades.filter { it.pedidoId == pedidoId } }

    override fun resumenActual(): ResumenPizzeria = leer {
        val validos = pedidos.filter { it.estado != EstadoPedido.CANCELADO }
        ResumenPizzeria(
            totalClientes = clientes.size,
            totalPedidos = pedidos.size,
            ultimoCliente = clientes.maxByOrNull { it.id }?.nombre,
            totalVendido = validos.sumOf { it.calcularTotal().total },
            pedidosPendientes = pedidos.count { it.estado == EstadoPedido.EN_PREPARACION },
            pedidosEnCamino = pedidos.count { it.estado == EstadoPedido.EN_CAMINO },
            repartidoresDisponibles = repartidores.count { it.disponible },
            ingredientesBajoStock = inventario.filterValues { it <= STOCK_BAJO }.keys.toList(),
            promocionVigente = hayPromocion(reloj().toLocalDate()),
            ultimaSincronizacion = ultimaSincronizacion
        )
    }

    override fun verificarStock(productos: List<Producto>): List<EstadoIngrediente> = leer {
        verificarDisponibilidad(inventario, calcularIngredientesDelPedido(productos))
    }

    private fun erroresCliente(datos: DatosCliente): String? {
        val errores = listOfNotNull(
            errorNombre(datos.nombre),
            errorTelefono(datos.telefono),
            errorCorreo(datos.correo),
            "Las preferencias admiten hasta $MAX_PREFERENCIAS caracteres.".takeIf { datos.preferencias.length > MAX_PREFERENCIAS }
        )
        return errores.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    private fun crearCliente(id: Int, datos: DatosCliente) = Cliente(
        id = id,
        nombre = datos.nombre.trim(),
        telefono = formatearTelefono(datos.telefono)!!,
        correo = datos.correo.trim().lowercase(),
        direccion = datos.direccion.trim().ifEmpty { Cliente.DIRECCION_RETIRO },
        preferencias = datos.preferencias.trim()
    )

    override suspend fun registrarCliente(datos: DatosCliente): Resultado<RegistroCliente> {
        erroresCliente(datos)?.let { return Resultado.Error(it) }
        simularAcceso()
        return modificar {
            val nuevo = crearCliente(siguienteIdCliente, datos)
            val mismoCorreo = clientes.find { it.correo == nuevo.correo }
            if (mismoCorreo != null && mismoCorreo != nuevo) {
                return@modificar Resultado.Error("El correo ${nuevo.correo} ya pertenece a ${mismoCorreo.nombre}.")
            }
            val (cliente, esNuevo) = registrarClienteSinDuplicar(clientes, nuevo)
            if (esNuevo) {
                siguienteIdCliente++
                anotar(TipoActividad.CLIENTE, "Cliente ${cliente.nombre} registrado", clienteId = cliente.id)
            }
            Resultado.Exito(RegistroCliente(cliente, esNuevo))
        }
    }

    override suspend fun actualizarCliente(id: Int, datos: DatosCliente): Resultado<Cliente> {
        erroresCliente(datos)?.let { return Resultado.Error(it) }
        simularAcceso()
        return modificar {
            val cliente = clientes.find { it.id == id }
                ?: return@modificar Resultado.Error("El cliente ya no existe.")
            val nuevo = crearCliente(id, datos)
            if (clientes.any { it.id != id && it.correo == nuevo.correo }) {
                return@modificar Resultado.Error("Otro cliente ya usa el correo ${nuevo.correo}.")
            }
            if (nuevo.esRetiroEnLocal && pedidos.any { it.cliente.id == id && it.estaActivo && !it.esRetiro }) {
                return@modificar Resultado.Error("Tiene pedidos a domicilio activos: no se puede quitar la dirección.")
            }
            cliente.actualizar(nuevo.nombre, nuevo.telefono, nuevo.correo, nuevo.direccion, nuevo.preferencias)
            anotar(TipoActividad.CLIENTE, "Datos de ${cliente.nombre} actualizados", clienteId = id)
            Resultado.Exito(cliente)
        }
    }

    override suspend fun eliminarCliente(id: Int): Resultado<String> {
        simularAcceso(0.6)
        return modificar {
            val cliente = clientes.find { it.id == id }
                ?: return@modificar Resultado.Error("El cliente ya no existe.")
            val activos = pedidos.count { it.cliente.id == id && it.estaActivo }
            if (activos > 0) {
                return@modificar Resultado.Error("${cliente.nombre} tiene $activos pedidos activos. Complétalos o cancélalos antes de eliminarlo.")
            }
            clientes.remove(cliente)
            anotar(TipoActividad.CLIENTE, "Cliente ${cliente.nombre} eliminado", clienteId = id)
            Resultado.Exito("Cliente ${cliente.nombre} eliminado.")
        }
    }

    override suspend fun confirmarPedido(
        cliente: Cliente,
        productos: List<Producto>,
        notas: String?,
        entrega: PreferenciaEntrega
    ): Resultado<PedidoConfirmado> {
        errorEntrega(cliente, entrega, reloj())?.let { return Resultado.Error(it) }
        simularAcceso()
        return modificar {
            if (clientes.none { it.id == cliente.id }) return@modificar Resultado.Error("El cliente ya no existe.")
            val pedido = Pedido(
                siguienteIdPedido, cliente, productos,
                notas?.trim()?.takeIf { it.isNotEmpty() }, reloj().toLocalDate(),
                entrega.copy(indicaciones = entrega.indicaciones?.trim()?.takeIf { it.isNotEmpty() })
            )
            ejecutarSeguro {
                pedido.calcularTotal()

                val faltantes = verificarDisponibilidad(inventario, calcularIngredientesDelPedido(productos))
                    .filterNot { it.suficiente }
                check(faltantes.isEmpty()) {
                    "No hay ingredientes suficientes: " + faltantes.joinToString { "${it.nombre} (faltan ${it.falta})" }
                }

                pedido.productosAgrupados().forEach { (producto, cantidad) ->
                    prepararLote(inventario, producto.ingredientes, cantidad)
                }

                pedidos += pedido
                siguienteIdPedido++
                anotar(
                    TipoActividad.PEDIDO_CREADO,
                    "Pedido N°${pedido.id} creado para ${cliente.nombre} (${pedido.entrega.descripcion})",
                    pedido.id, cliente.id
                )
                val mensajeEntrega = if (pedido.entrega.horario != null) {
                    "Entrega programada para las ${formatearHora(pedido.entrega.horario!!)}."
                } else {
                    asignarEntrega(pedido)
                }
                PedidoConfirmado(pedido, mensajeEntrega)
            }
        }
    }

    // retiro en local queda Listo, despacho va al repartidor disponible más cercano
    private fun asignarEntrega(pedido: Pedido, autor: String = operador): String {
        val mensaje = if (pedido.esRetiro) {
            pedido.cambiarEstado(EstadoPedido.LISTO)
            "El cliente retira en el local. Pedido listo."
        } else {
            val masCercano = repartidores.sortedBy { it.distanciaKm }.find { it.disponible }
                ?: return "No hay repartidores disponibles. El pedido queda en preparación."
            masCercano.entregarPedido(pedido)
        }
        anotar(TipoActividad.CAMBIO_ESTADO, "Pedido N°${pedido.id}: ${pedido.estado.descripcion}. $mensaje", pedido.id, pedido.cliente.id, autor)
        return mensaje
    }

    override suspend fun actualizarPedido(pedidoId: Int, notas: String?, entrega: PreferenciaEntrega): Resultado<String> {
        simularAcceso(0.6)
        return modificar {
            val pedido = pedidos.find { it.id == pedidoId }
                ?: return@modificar Resultado.Error("No existe el pedido N°$pedidoId.")
            if (!pedido.puedeEditarse) {
                return@modificar Resultado.Error("El pedido N°$pedidoId ya salió de cocina y no se puede modificar.")
            }
            errorEntrega(pedido.cliente, entrega, reloj())?.let { return@modificar Resultado.Error(it) }
            if ((notas?.length ?: 0) > MAX_NOTA) return@modificar Resultado.Error("Las notas admiten hasta $MAX_NOTA caracteres.")

            pedido.actualizar(
                notas?.trim()?.takeIf { it.isNotEmpty() },
                entrega.copy(indicaciones = entrega.indicaciones?.trim()?.takeIf { it.isNotEmpty() })
            )
            anotar(
                TipoActividad.PEDIDO_ACTUALIZADO,
                "Pedido N°$pedidoId actualizado: ${pedido.entrega.descripcion}", pedidoId, pedido.cliente.id
            )
            Resultado.Exito("Pedido N°$pedidoId actualizado.")
        }
    }

    override suspend fun avanzarEstado(pedidoId: Int, automatico: Boolean): Resultado<String> {
        simularAcceso(0.6)
        return modificar {
            val pedido = pedidos.find { it.id == pedidoId }
                ?: return@modificar Resultado.Error("No existe el pedido N°$pedidoId.")
            val autor = if (automatico) AUTOR_SEGUIMIENTO else operador

            val resultado = when (pedido.estado) {
                EstadoPedido.EN_PREPARACION -> {
                    val mensaje = asignarEntrega(pedido, autor)
                    return@modificar if (pedido.estado == EstadoPedido.EN_PREPARACION) Resultado.Error(mensaje) else Resultado.Exito(mensaje)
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
                EstadoPedido.ENTREGADO -> return@modificar Resultado.Error("El pedido N°${pedido.id} ya fue entregado.")
                EstadoPedido.CANCELADO -> return@modificar Resultado.Error("El pedido N°${pedido.id} está cancelado.")
            }
            anotar(TipoActividad.CAMBIO_ESTADO, "Pedido N°${pedido.id}: ${pedido.estado.descripcion}", pedido.id, pedido.cliente.id, autor)
            resultado
        }
    }

    // los ingredientes del pedido cancelado vuelven al inventario
    override suspend fun cancelarPedido(pedidoId: Int): Resultado<String> {
        simularAcceso(0.6)
        return modificar {
            val pedido = pedidos.find { it.id == pedidoId }
                ?: return@modificar Resultado.Error("No existe el pedido N°$pedidoId.")
            if (!pedido.puedeCancelarse) {
                return@modificar Resultado.Error("El pedido N°$pedidoId ya salió del local y no se puede cancelar.")
            }
            pedido.cambiarEstado(EstadoPedido.CANCELADO)
            devolverIngredientes(pedido)
            anotar(TipoActividad.CAMBIO_ESTADO, "Pedido N°$pedidoId: Cancelado", pedidoId, pedido.cliente.id)
            Resultado.Exito("Pedido N°$pedidoId cancelado.")
        }
    }

    // un pedido en preparación devuelve sus ingredientes; el historial se conserva
    override suspend fun eliminarPedido(pedidoId: Int): Resultado<String> {
        simularAcceso(0.6)
        return modificar {
            val pedido = pedidos.find { it.id == pedidoId }
                ?: return@modificar Resultado.Error("No existe el pedido N°$pedidoId.")
            if (!pedido.puedeEliminarse) {
                return@modificar Resultado.Error("El pedido N°$pedidoId está ${pedido.estado.descripcion.lowercase()}: complétalo o cancélalo antes de eliminarlo.")
            }
            if (pedido.estado == EstadoPedido.EN_PREPARACION) devolverIngredientes(pedido)
            pedidos.remove(pedido)
            anotar(TipoActividad.PEDIDO_ELIMINADO, "Pedido N°$pedidoId de ${pedido.cliente.nombre} eliminado", pedidoId, pedido.cliente.id)
            Resultado.Exito("Pedido N°$pedidoId eliminado.")
        }
    }

    private fun devolverIngredientes(pedido: Pedido) {
        calcularIngredientesDelPedido(pedido.productos).forEach { (ingrediente, cantidad) ->
            reabastecer(inventario, ingrediente, cantidad)
        }
    }

    override suspend fun reabastecerIngrediente(ingrediente: String, cantidad: Int): Resultado<Int> {
        simularAcceso(0.6)
        return modificar {
            ejecutarSeguro {
                require(ingrediente in inventario) { "No existe el ingrediente $ingrediente." }
                reabastecer(inventario, ingrediente, cantidad)
                anotar(TipoActividad.INVENTARIO, "$ingrediente: +$cantidad unidades")
                inventario.getValue(ingrediente)
            }
        }
    }

    private fun errorNota(texto: String): String? = when {
        texto.isBlank() -> "La nota no puede estar vacía."
        texto.length > MAX_NOTA -> "La nota admite hasta $MAX_NOTA caracteres."
        else -> null
    }

    override suspend fun agregarNota(pedidoId: Int, texto: String): Resultado<Actividad> {
        errorNota(texto)?.let { return Resultado.Error(it) }
        simularAcceso(0.4)
        return modificar {
            val pedido = pedidos.find { it.id == pedidoId }
                ?: return@modificar Resultado.Error("No existe el pedido N°$pedidoId.")
            Resultado.Exito(anotar(TipoActividad.NOTA, texto.trim(), pedidoId, pedido.cliente.id))
        }
    }

    override suspend fun editarNota(actividadId: Int, texto: String): Resultado<Actividad> {
        errorNota(texto)?.let { return Resultado.Error(it) }
        simularAcceso(0.4)
        return modificar {
            val indice = actividades.indexOfFirst { it.id == actividadId && it.esNota }
            if (indice == -1) return@modificar Resultado.Error("La nota ya no existe.")
            val editada = actividades[indice].copy(descripcion = texto.trim(), editada = true)
            actividades[indice] = editada
            Resultado.Exito(editada)
        }
    }

    override suspend fun eliminarNota(actividadId: Int): Resultado<String> {
        simularAcceso(0.4)
        return modificar {
            val eliminada = actividades.removeAll { it.id == actividadId && it.esNota }
            if (eliminada) Resultado.Exito("Nota eliminada.") else Resultado.Error("La nota ya no existe.")
        }
    }

    override fun registrarActividad(tipo: TipoActividad, descripcion: String, pedidoId: Int?, clienteId: Int?) {
        modificar { anotar(tipo, descripcion, pedidoId, clienteId) }
    }

    override fun actualizarProgreso(pedidoId: Int, progreso: Float) {
        modificar { pedidos.find { it.id == pedidoId }?.registrarProgreso(progreso) }
    }

    override fun establecerOperador(nombre: String?) {
        operador = nombre ?: DatosIniciales.AUTOR_SISTEMA
    }

    override fun sincronizar(): Int = modificar {
        ultimaSincronizacion = reloj()
        val activos = pedidos.count { it.estaActivo }
        anotar(TipoActividad.SINCRONIZACION, "Sincronización por Wi-Fi: $activos pedidos activos", autor = DatosIniciales.AUTOR_SISTEMA)
        activos
    }

    companion object {
        const val AUTOR_SEGUIMIENTO = "Seguimiento automático"
    }
}
