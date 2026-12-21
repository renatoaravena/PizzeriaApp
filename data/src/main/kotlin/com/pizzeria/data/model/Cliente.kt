package com.pizzeria.data.model

class Cliente(
    val id: Int,
    nombre: String,
    telefono: String,
    correo: String,
    direccion: String,
    preferencias: String = ""
) : Usuario(nombre, telefono, correo) {

    var direccion: String = direccion
        internal set

    // gustos del cliente para atenderlo mejor (ej: sin cebolla, masa delgada)
    var preferencias: String = preferencias
        internal set

    companion object {
        // dirección que se usa cuando el cliente no ingresa una
        const val DIRECCION_RETIRO = "Retiro en local"
    }

    // true cuando no tiene dirección de despacho
    val esRetiroEnLocal: Boolean
        get() = direccion == DIRECCION_RETIRO

    internal fun actualizar(nombre: String, telefono: String, correo: String, direccion: String, preferencias: String) {
        this.nombre = nombre
        this.telefono = telefono
        this.correo = correo
        this.direccion = direccion
        this.preferencias = preferencias
    }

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
