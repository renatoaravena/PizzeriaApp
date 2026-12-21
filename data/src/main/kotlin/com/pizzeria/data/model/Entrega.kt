package com.pizzeria.data.model

import com.pizzeria.utils.formatearHora
import java.time.LocalTime

enum class TipoEntrega(val descripcion: String) {
    DOMICILIO("Despacho a domicilio"),
    RETIRO("Retiro en local")
}

// horario null = lo antes posible
data class PreferenciaEntrega(
    val tipo: TipoEntrega,
    val horario: LocalTime? = null,
    val indicaciones: String? = null
) {
    val descripcion: String
        get() = buildString {
            append(tipo.descripcion)
            append(if (horario == null) ", lo antes posible" else ", a las ${formatearHora(horario)}")
        }

    companion object {
        fun para(cliente: Cliente) =
            PreferenciaEntrega(if (cliente.esRetiroEnLocal) TipoEntrega.RETIRO else TipoEntrega.DOMICILIO)
    }
}
