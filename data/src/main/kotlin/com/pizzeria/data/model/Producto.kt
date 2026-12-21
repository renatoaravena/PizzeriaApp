package com.pizzeria.data.model

import com.pizzeria.utils.formatearPesos

// open para que Pizza, Bebida y Extra puedan heredar
open class Producto(
    val nombre: String,
    val precio: Double,
    val categoria: Categoria,
    val ingredientes: List<Ingrediente>
) {
    enum class Categoria(val descripcion: String) {
        PIZZA("Pizza"),
        BEBIDA("Bebida"),
        INGREDIENTE("Extra")
    }

    // no deja crear productos con precio 0 o sin ingredientes
    init {
        require(precio > 0) { "El precio de '$nombre' debe ser mayor a 0." }
        require(ingredientes.isNotEmpty()) { "El producto '$nombre' debe usar al menos un ingrediente." }
    }

    // las pizzas agregan el tamaño
    open val nombreCompleto: String get() = nombre

    // ej: Masa (x1), Salsa de tomate (x1)
    val detalleIngredientes: String
        get() = ingredientes.joinToString(", ") { "${it.nombre} (x${it.cantidadPorUnidad})" }

    fun detallarProducto(): String =
        "[${categoria.descripcion}] $nombreCompleto - ${formatearPesos(precio)} | Usa: $detalleIngredientes"

    // mismo nombre y categoría = mismo producto, aunque cambie el precio
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Producto) return false
        return nombre == other.nombre && categoria == other.categoria
    }

    override fun hashCode(): Int = 31 * nombre.hashCode() + categoria.hashCode()

    override fun toString(): String = "$nombre (${categoria.descripcion})"
}
