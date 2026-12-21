package com.pizzeria.data.logic

import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.TipoEntrega
import java.time.LocalDateTime
import java.time.LocalTime

// una entrega programada necesita al menos este margen y se avisa antes de la hora
const val ANTICIPACION_MINIMA_MIN = 12L
const val AVISO_PREVIO_MIN = 10L
const val MAX_INDICACIONES = 100

val HORA_APERTURA: LocalTime = LocalTime.of(12, 0)
val HORA_CIERRE: LocalTime = LocalTime.of(23, 30)

fun errorEntrega(cliente: Cliente, entrega: PreferenciaEntrega, ahora: LocalDateTime): String? {
    val horario = entrega.horario
    return when {
        entrega.tipo == TipoEntrega.DOMICILIO && cliente.esRetiroEnLocal ->
            "${cliente.nombre} no tiene dirección: el pedido debe ser con retiro en local."
        (entrega.indicaciones?.length ?: 0) > MAX_INDICACIONES ->
            "Las indicaciones admiten hasta $MAX_INDICACIONES caracteres."
        horario == null -> null
        horario.isBefore(HORA_APERTURA) || horario.isAfter(HORA_CIERRE) ->
            "El horario de entrega es entre las 12:00 y las 23:30."
        horario.isBefore(ahora.toLocalTime().plusMinutes(ANTICIPACION_MINIMA_MIN)) || horario.isBefore(ahora.toLocalTime()) ->
            "Programa la entrega al menos $ANTICIPACION_MINIMA_MIN minutos después de ahora."
        else -> null
    }
}

// momento del recordatorio de una entrega programada para hoy
fun momentoRecordatorio(entrega: PreferenciaEntrega, ahora: LocalDateTime): LocalDateTime? =
    entrega.horario?.let { ahora.toLocalDate().atTime(it).minusMinutes(AVISO_PREVIO_MIN) }
