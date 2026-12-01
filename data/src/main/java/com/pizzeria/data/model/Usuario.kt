package com.pizzeria.data.model

// clase base de Cliente y Repartidor
open class Usuario(
    val nombre: String,
    val telefono: String,
    val correo: String
) {
    // open para que cada clase hija agregue sus datos
    open fun descripcion(): String = "$nombre | Tel: $telefono | Correo: $correo"
}
