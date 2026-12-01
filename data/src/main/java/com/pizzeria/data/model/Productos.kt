package com.pizzeria.data.model

// cuántas unidades de este ingrediente usa una unidad del producto
data class Ingrediente(val nombre: String, val cantidadPorUnidad: Int)

// marca los productos que tienen descuento de promoción, RUNTIME para poder leerla con reflection
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
annotation class Promocionable(val descripcion: String = "Califica para promociones")

@Promocionable("Las pizzas participan en las promociones")
class Pizza(
    nombre: String,
    precio: Double,
    ingredientes: List<Ingrediente>
) : Producto(nombre, precio, Categoria.PIZZA, ingredientes)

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
