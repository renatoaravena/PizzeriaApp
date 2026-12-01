package com.pizzeria.utils

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val localeChile: Locale = Locale.forLanguageTag("es-CL")
private val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", localeChile)

// 8990.0 -> $8.990
fun formatearPesos(monto: Double): String =
    "\$" + String.format(localeChile, "%,.0f", monto)

// 2026-11-05 -> 05-11-2026
fun formatearFecha(fecha: LocalDate): String = fecha.format(formatoFecha)

// 0.15 -> 15%
fun formatearPorcentaje(tasa: Double): String = "${(tasa * 100).toInt()}%"
