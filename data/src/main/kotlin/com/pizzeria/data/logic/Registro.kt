package com.pizzeria.data.logic

import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Producto

// si el cliente ya existe (mismo nombre y correo) se usa el guardado, el Boolean dice si es nuevo
fun registrarClienteSinDuplicar(clientes: MutableList<Cliente>, nuevo: Cliente): Pair<Cliente, Boolean> {
    val existente = clientes.find { it == nuevo }   // == usa el equals() de Cliente
    if (existente != null) return existente to false
    clientes.add(nuevo)
    return nuevo to true
}

// no agrega productos repetidos (mismo nombre y categoría), retorna false si ya estaba
fun registrarProductoSinDuplicar(menu: MutableList<Producto>, nuevo: Producto): Boolean {
    if (nuevo in menu) return false   // "in" usa el equals() de Producto
    menu.add(nuevo)
    return true
}
