package com.pizzeria.data.logic

import com.pizzeria.data.model.Ingrediente
import com.pizzeria.data.model.Producto

// con 3 o menos unidades se considera stock bajo
const val STOCK_BAJO = 3

// lo que necesita el pedido de un ingrediente vs lo que hay
data class EstadoIngrediente(val nombre: String, val necesario: Int, val disponible: Int) {
    val suficiente: Boolean get() = disponible >= necesario
    val falta: Int get() = (necesario - disponible).coerceAtLeast(0)
    val agotado: Boolean get() = disponible == 0

    val descripcion: String
        get() = when {
            suficiente -> "$nombre: se necesitan $necesario, hay $disponible"
            agotado -> "$nombre: se necesitan $necesario, no hay stock"
            else -> "$nombre: se necesitan $necesario, solo hay $disponible"
        }
}

// unidades de cada ingrediente para preparar varias unidades de un producto
fun calcularIngredientesNecesarios(ingredientes: List<Ingrediente>, unidades: Int): Map<String, Int> =
    ingredientes.associate { it.nombre to it.cantidadPorUnidad * unidades }

// junta los ingredientes de todos los productos del pedido
fun calcularIngredientesDelPedido(productos: List<Producto>): Map<String, Int> {
    val total = mutableMapOf<String, Int>()
    for ((producto, cantidad) in productos.groupingBy { it }.eachCount()) {
        for ((ingrediente, necesario) in calcularIngredientesNecesarios(producto.ingredientes, cantidad)) {
            total[ingrediente] = (total[ingrediente] ?: 0) + necesario
        }
    }
    return total
}

// un EstadoIngrediente por cada ingrediente que pide el pedido
fun verificarDisponibilidad(inventario: Map<String, Int>, necesarios: Map<String, Int>): List<EstadoIngrediente> =
    necesarios.map { (ingrediente, necesario) ->
        EstadoIngrediente(ingrediente, necesario, inventario[ingrediente] ?: 0)
    }

// descuenta los ingredientes, check() lanza IllegalStateException si no alcanza
fun prepararLote(
    inventario: MutableMap<String, Int>,
    ingredientes: List<Ingrediente>,
    unidades: Int
): Map<String, Int> {
    val necesarios = calcularIngredientesNecesarios(ingredientes, unidades)
    for ((nombre, cantidad) in necesarios) {
        val disponible = inventario[nombre] ?: 0
        check(disponible >= cantidad) { "Inventario insuficiente de $nombre: se necesitan $cantidad y hay $disponible." }
    }
    for ((nombre, cantidad) in necesarios) {
        inventario[nombre] = (inventario[nombre] ?: 0) - cantidad
    }
    return necesarios
}

// require() no deja agregar cantidades negativas
fun reabastecer(inventario: MutableMap<String, Int>, ingrediente: String, cantidad: Int) {
    require(cantidad >= 0) { "No se puede agregar una cantidad negativa ($cantidad) al inventario de $ingrediente." }
    inventario[ingrediente] = (inventario[ingrediente] ?: 0) + cantidad
}
