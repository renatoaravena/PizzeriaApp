package com.pizzeria.data.logic

import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Producto.Categoria
import com.pizzeria.data.model.Promocionable
import java.time.LocalDate
import kotlin.math.round

const val TASA_IVA = 0.19            // impuesto: 19%
const val TASA_DESCUENTO = 0.10      // descuento por cantidad: 10%
const val PIZZAS_PARA_DESCUENTO = 3  // el descuento aplica con MÁS de 3 pizzas (4 o más)
const val TASA_PROMOCION = 0.15      // descuento de promoción: 15%

// periodo de la promoción, se usa como: fecha in PERIODO_PROMOCION
val PERIODO_PROMOCION: ClosedRange<LocalDate> = LocalDate.of(2026, 11, 1)..LocalDate.of(2026, 12, 31)

// todos los montos del pedido juntos
data class TotalesPedido(
    val subtotal: Double,
    val descuentoCantidad: Double,
    val descuentoPromocion: Double,
    val impuestos: Double,
    val total: Double
) {
    val descuento: Double
        get() = descuentoCantidad + descuentoPromocion
}

fun calcularTotalPedido(productos: List<Producto>, fecha: LocalDate): TotalesPedido {
    require(productos.isNotEmpty()) { "El pedido debe tener al menos un producto." }

    val subtotal = productos.sumOf { it.precio }
    require(subtotal > 0) { "El costo del pedido no es válido: $subtotal" }

    // 10% si hay más de 3 pizzas
    val cantidadPizzas = productos.count { it.categoria == Categoria.PIZZA }
    val descuentoCantidad = if (cantidadPizzas > PIZZAS_PARA_DESCUENTO) round(subtotal * TASA_DESCUENTO) else 0.0

    // 15% solo a los productos con @Promocionable y si la fecha está en el periodo
    val descuentoPromocion = if (fecha in PERIODO_PROMOCION) {
        round(productos.filter { esPromocionable(it) }.sumOf { it.precio } * TASA_PROMOCION)
    } else {
        0.0
    }

    val baseImponible = subtotal - descuentoCantidad - descuentoPromocion
    val impuestos = round(baseImponible * TASA_IVA)

    return TotalesPedido(
        subtotal = subtotal,
        descuentoCantidad = descuentoCantidad,
        descuentoPromocion = descuentoPromocion,
        impuestos = impuestos,
        total = baseImponible + impuestos
    )
}

// revisa con reflection si la clase del producto tiene @Promocionable
fun esPromocionable(producto: Producto): Boolean =
    producto.javaClass.isAnnotationPresent(Promocionable::class.java)

// texto de la anotación, null si no la tiene
fun descripcionPromocion(producto: Producto): String? =
    producto.javaClass.getAnnotation(Promocionable::class.java)?.descripcion

// true si la fecha está dentro del periodo de promoción
fun hayPromocion(fecha: LocalDate = LocalDate.now()): Boolean = fecha in PERIODO_PROMOCION
