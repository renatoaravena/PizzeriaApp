package com.pizzeria.utils

// para devolver el error a la pantalla en vez de imprimirlo como en la versión de consola
sealed class Resultado<out T> {
    data class Exito<out T>(val valor: T) : Resultado<T>()
    data class Error(val mensaje: String) : Resultado<Nothing>()
}

// convierte los errores de require() y check() en Resultado.Error
inline fun <T> ejecutarSeguro(bloque: () -> T): Resultado<T> =
    try {
        Resultado.Exito(bloque())
    } catch (e: IllegalArgumentException) {
        Resultado.Error(e.message ?: "Dato inválido.")
    } catch (e: IllegalStateException) {
        Resultado.Error(e.message ?: "Operación no válida.")
    }
