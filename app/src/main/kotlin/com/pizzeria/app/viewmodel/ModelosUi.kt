package com.pizzeria.app.viewmodel

import com.pizzeria.app.util.Enlaces
import com.pizzeria.data.logic.TotalesPedido
import com.pizzeria.data.logic.esPromocionable
import com.pizzeria.data.model.Actividad
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Pizza
import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Repartidor
import com.pizzeria.data.model.Tamano
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.ResumenPizzeria
import com.pizzeria.utils.formatearFecha
import com.pizzeria.utils.formatearFechaHora
import com.pizzeria.utils.formatearHora
import com.pizzeria.utils.formatearPesos
import java.time.LocalTime

// Datos listos para mostrar: las pantallas no calculan ni formatean nada

data class ResumenUi(
    val totalClientes: Int,
    val totalPedidos: Int,
    val ultimoCliente: String,
    val totalVendido: String,
    val pedidosPendientes: Int,
    val pedidosEnCamino: Int,
    val repartidoresDisponibles: Int,
    val bajoStock: String?,
    val promocion: Boolean,
    val ultimaSincronizacion: String?
)

data class LineaPedidoUi(val descripcion: String, val precio: String, val ingredientes: String)

data class PedidoUi(
    val id: Int,
    val clienteId: Int,
    val cliente: String,
    val telefono: String,
    val preferenciasCliente: String?,
    val clienteConDireccion: Boolean,
    val entrega: String,
    val tipoEntrega: TipoEntrega,
    val horario: LocalTime?,
    val indicaciones: String?,
    val fecha: String,
    val estado: EstadoPedido,
    val lineas: List<LineaPedidoUi>,
    val subtotal: String,
    val descuentos: String?,
    val iva: String,
    val total: String,
    val repartidor: String?,
    val progreso: Float?,
    val notas: String?,
    val accion: String?,
    val puedeCancelar: Boolean,
    val puedeEditar: Boolean,
    val puedeEliminar: Boolean,
    val textoCompartir: String
)

data class ClienteUi(
    val id: Int,
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String,
    val preferencias: String,
    val esRetiro: Boolean,
    val pedidosActivos: Int,
    val historial: List<String>
)

data class ProductoUi(
    val clave: String,
    val nombre: String,
    val precio: String,
    val categoria: Producto.Categoria,
    val ingredientes: String,
    val promocion: Boolean,
    val precios: Map<Tamano, String>
) {
    val esPizza: Boolean get() = precios.isNotEmpty()
}

data class StockUi(val ingrediente: String, val cantidad: Int, val bajo: Boolean)

data class RepartidorUi(
    val nombre: String,
    val telefono: String,
    val distancia: String,
    val disponible: Boolean,
    val pedidoId: Int?,
    val destino: String?,
    val progreso: Float?
)

data class ActividadUi(
    val id: Int,
    val fechaHora: String,
    val tipo: TipoActividad,
    val descripcion: String,
    val autor: String,
    val pedidoId: Int?,
    val editable: Boolean,
    val editada: Boolean
)

data class TotalesUi(val subtotal: String, val descuentos: String, val iva: String, val total: String)

fun ResumenPizzeria.aUi() = ResumenUi(
    totalClientes = totalClientes,
    totalPedidos = totalPedidos,
    ultimoCliente = ultimoCliente ?: "-",
    totalVendido = formatearPesos(totalVendido),
    pedidosPendientes = pedidosPendientes,
    pedidosEnCamino = pedidosEnCamino,
    repartidoresDisponibles = repartidoresDisponibles,
    bajoStock = ingredientesBajoStock.takeIf { it.isNotEmpty() }?.joinToString(", "),
    promocion = promocionVigente,
    ultimaSincronizacion = ultimaSincronizacion?.let { formatearHora(it.toLocalTime()) }
)

fun TotalesPedido.aUi() = TotalesUi(
    subtotal = formatearPesos(subtotal),
    descuentos = "-" + formatearPesos(descuento),
    iva = formatearPesos(impuestos),
    total = formatearPesos(total)
)

fun Pedido.aUi(): PedidoUi {
    val totales = calcularTotal()
    val lineas = productosAgrupados().map { (producto, cantidad) ->
        LineaPedidoUi(
            "$cantidad x ${producto.nombreCompleto}",
            formatearPesos(producto.precio * cantidad),
            producto.ingredientes.joinToString(", ") { it.nombre }
        )
    }
    val accion = when (estado) {
        EstadoPedido.EN_PREPARACION -> if (esRetiro) "Marcar listo" else "Despachar"
        EstadoPedido.LISTO -> "Marcar retirado"
        EstadoPedido.EN_CAMINO -> "Marcar entregado"
        EstadoPedido.ENTREGADO, EstadoPedido.CANCELADO -> null
    }
    val compartir = buildString {
        appendLine("Pedido N°$id - PizzeriaApp")
        appendLine("Cliente: ${cliente.nombre}")
        appendLine("Estado: ${estado.descripcion}")
        appendLine("Entrega: ${entrega.descripcion}")
        lineas.forEach { appendLine("${it.descripcion}  ${it.precio}") }
        appendLine("Total: ${formatearPesos(totales.total)}")
        append("Ver pedido: ${Enlaces.pedido(id)}")
    }
    return PedidoUi(
        id = id,
        clienteId = cliente.id,
        cliente = cliente.nombre,
        telefono = cliente.telefono,
        preferenciasCliente = cliente.preferencias.ifBlank { null },
        clienteConDireccion = !cliente.esRetiroEnLocal,
        entrega = if (esRetiro) entrega.descripcion else "${entrega.descripcion} a ${cliente.direccion}",
        tipoEntrega = entrega.tipo,
        horario = entrega.horario,
        indicaciones = entrega.indicaciones,
        fecha = formatearFecha(fecha),
        estado = estado,
        lineas = lineas,
        subtotal = formatearPesos(totales.subtotal),
        descuentos = if (totales.descuento > 0) "-" + formatearPesos(totales.descuento) else null,
        iva = formatearPesos(totales.impuestos),
        total = formatearPesos(totales.total),
        repartidor = repartidor?.nombre,
        progreso = progresoEntrega.takeIf { estado == EstadoPedido.EN_CAMINO },
        notas = notas,
        accion = accion,
        puedeCancelar = puedeCancelarse,
        puedeEditar = puedeEditarse,
        puedeEliminar = puedeEliminarse,
        textoCompartir = compartir
    )
}

fun Cliente.aUi(pedidos: List<Pedido>) = ClienteUi(
    id = id,
    nombre = nombre,
    telefono = telefono,
    correo = correo,
    direccion = direccion,
    preferencias = preferencias,
    esRetiro = esRetiroEnLocal,
    pedidosActivos = pedidos.count { it.estaActivo },
    historial = pedidos.sortedByDescending { it.id }.map {
        "N°${it.id} | ${formatearFecha(it.fecha)} | ${it.estado.descripcion} | ${formatearPesos(it.calcularTotal().total)}"
    }
)

// clave del producto en el formulario: las pizzas se separan por tamaño
fun claveProducto(nombre: String, tamano: Tamano? = null) = if (tamano == null) nombre else "$nombre|${tamano.name}"

fun Producto.aUi() = ProductoUi(
    clave = nombre,
    nombre = nombre,
    precio = formatearPesos(precio),
    categoria = categoria,
    ingredientes = ingredientes.joinToString(", ") { it.nombre },
    promocion = esPromocionable(this),
    precios = if (this is Pizza) Tamano.entries.associateWith { formatearPesos(conTamano(it).precio) } else emptyMap()
)

fun Repartidor.aUi(pedidoEnCurso: Pedido?) = RepartidorUi(
    nombre = nombre,
    telefono = telefono,
    distancia = "$distanciaKm km del local",
    disponible = disponible,
    pedidoId = pedidoEnCurso?.id,
    destino = pedidoEnCurso?.cliente?.direccion,
    progreso = pedidoEnCurso?.progresoEntrega
)

fun Actividad.aUi() = ActividadUi(
    id = id,
    fechaHora = formatearFechaHora(fechaHora),
    tipo = tipo,
    descripcion = descripcion,
    autor = autor,
    pedidoId = pedidoId,
    editable = esNota,
    editada = editada
)
