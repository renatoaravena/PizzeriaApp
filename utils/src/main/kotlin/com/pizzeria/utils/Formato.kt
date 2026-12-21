package com.pizzeria.utils

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val localeChile: Locale = Locale.forLanguageTag("es-CL")
private val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", localeChile)

// 8990.0 -> $8.990
fun formatearPesos(monto: Double): String =
    "\$" + String.format(localeChile, "%,.0f", monto)

private val formatoHora: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", localeChile)

// 2026-11-05 -> 05-11-2026
fun formatearFecha(fecha: LocalDate): String = fecha.format(formatoFecha)

fun formatearHora(hora: LocalTime): String = hora.format(formatoHora)

// 05-11-2026 13:40
fun formatearFechaHora(fechaHora: LocalDateTime): String =
    "${formatearFecha(fechaHora.toLocalDate())} ${formatearHora(fechaHora.toLocalTime())}"

// 0.15 -> 15%
fun formatearPorcentaje(tasa: Double): String = "${(tasa * 100).toInt()}%"
