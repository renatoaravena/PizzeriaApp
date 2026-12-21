package com.pizzeria.data.model

// clase base de Cliente y Repartidor; los datos solo cambian desde el repositorio
open class Usuario(
    nombre: String,
    telefono: String,
    correo: String
) {
    var nombre: String = nombre
        internal set
    var telefono: String = telefono
        internal set
    var correo: String = correo
        internal set

    // open para que cada clase hija agregue sus datos
    open fun descripcion(): String = "$nombre | Tel: $telefono | Correo: $correo"
}
