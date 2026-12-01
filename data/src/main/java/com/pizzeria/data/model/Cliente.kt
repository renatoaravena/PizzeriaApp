package com.pizzeria.data.model

class Cliente(
    nombre: String,
    telefono: String,
    correo: String,
    val direccion: String
) : Usuario(nombre, telefono, correo) {

    companion object {
        // dirección que se usa cuando el cliente no ingresa una
        const val DIRECCION_RETIRO = "Retiro en local"
    }

    // true cuando no hay despacho a domicilio
    val esRetiroEnLocal: Boolean
        get() = direccion == DIRECCION_RETIRO

    override fun descripcion(): String = "Cliente: ${super.descripcion()} | Dirección: $direccion"

    // permite hacer val (nombre, correo, telefono) = cliente
    operator fun component1(): String = nombre
    operator fun component2(): String = correo
    operator fun component3(): String = telefono

    // iguales si tienen el mismo nombre (sin importar mayúsculas) y el mismo correo
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Cliente) return false
        return nombre.equals(other.nombre, ignoreCase = true) && correo == other.correo
    }

    // usa lowercase() para que sea coherente con equals()
    override fun hashCode(): Int = 31 * nombre.lowercase().hashCode() + correo.hashCode()
}
