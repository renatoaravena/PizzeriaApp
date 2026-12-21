package com.pizzeria.data.model

import kotlin.math.roundToLong

// cuántas unidades de este ingrediente usa una unidad del producto
data class Ingrediente(val nombre: String, val cantidadPorUnidad: Int)

// marca los productos que tienen descuento de promoción, RUNTIME para poder leerla con reflection
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
annotation class Promocionable(val descripcion: String = "Califica para promociones")

enum class Tamano(val descripcion: String, val factorPrecio: Double) {
    PERSONAL("Personal", 0.75),
    MEDIANA("Mediana", 1.0),
    FAMILIAR("Familiar", 1.35)
}

// el precio se ajusta al tamaño y se redondea a la decena
@Promocionable("Las pizzas participan en las promociones")
class Pizza(
    nombre: String,
    val precioBase: Double,
    ingredientes: List<Ingrediente>,
    val tamano: Tamano = Tamano.MEDIANA
) : Producto(nombre, precioPorTamano(precioBase, tamano), Categoria.PIZZA, ingredientes) {

    fun conTamano(nuevo: Tamano): Pizza = if (nuevo == tamano) this else Pizza(nombre, precioBase, ingredientes, nuevo)

    override val nombreCompleto: String get() = "$nombre ${tamano.descripcion}"

    override fun equals(other: Any?): Boolean = other is Pizza && super.equals(other) && tamano == other.tamano

    override fun hashCode(): Int = 31 * super.hashCode() + tamano.hashCode()

    override fun toString(): String = "$nombreCompleto (${categoria.descripcion})"

    companion object {
        fun precioPorTamano(precioBase: Double, tamano: Tamano): Double =
            (precioBase * tamano.factorPrecio / 10).roundToLong() * 10.0
    }
}

@Promocionable("Las bebidas participan en las promociones")
class Bebida(
    nombre: String,
    precio: Double,
    ingredientes: List<Ingrediente>
) : Producto(nombre, precio, Categoria.BEBIDA, ingredientes)

// los extras no tienen @Promocionable, así que no llevan descuento
class Extra(
    nombre: String,
    precio: Double,
    ingredientes: List<Ingrediente>
) : Producto(nombre, precio, Categoria.INGREDIENTE, ingredientes)
