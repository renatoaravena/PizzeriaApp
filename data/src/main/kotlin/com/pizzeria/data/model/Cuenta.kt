package com.pizzeria.data.model

enum class Rol(val descripcion: String) {
    PERSONAL("Personal"),
    CLIENTE("Cliente")
}

// hash y sal null = cuenta de cliente que todavía no crea su contraseña
class Cuenta(
    val correo: String,
    val nombre: String,
    val rol: Rol,
    val clienteId: Int? = null,
    var hash: ByteArray? = null,
    var sal: ByteArray? = null
) {
    var intentosFallidos: Int = 0
    var bloqueadaHasta: Long = 0L

    val tieneContrasena: Boolean get() = hash != null && sal != null
}

data class Sesion(val correo: String, val nombre: String, val rol: Rol, val clienteId: Int? = null)
