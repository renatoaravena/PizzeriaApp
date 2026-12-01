package com.pizzeria.utils

// texto@dominio.extension
private val regexCorreo = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$")

// 56 + 9 + 8 dígitos
private val regexTelefono = Regex("^(56)(9)(\\d{4})(\\d{4})$")

fun esCorreoValido(entrada: String): Boolean = regexCorreo.matches(entrada.trim())

// solo letras (con tildes y ñ) y espacios, mínimo 2 letras
fun esNombreValido(entrada: String): Boolean {
    val soloLetrasYEspacios = entrada.all { it.isLetter() || it == ' ' }
    val cantidadLetras = entrada.count { it.isLetter() }
    return soloLetrasYEspacios && cantidadLetras >= 2
}

// deja el teléfono como +56 9 1234 5678, retorna null si no es válido
fun formatearTelefono(entrada: String): String? {
    // solo se aceptan dígitos, espacios, guiones, paréntesis y +
    if (entrada.isBlank() || !entrada.all { it.isDigit() || it in " -+()" }) return null

    var digitos = entrada.filter { it.isDigit() }

    // con 9 dígitos se asume que falta el 56
    if (digitos.length == 9) digitos = "56$digitos"

    // tiene que quedar con 11 dígitos y empezar con 569
    val partes = regexTelefono.matchEntire(digitos) ?: return null

    // separa los 4 grupos de la regex
    val (pais, prefijo, parte1, parte2) = partes.destructured
    return "+$pais $prefijo $parte1 $parte2"
}

// para los formularios: null si el dato está bien, si no el mensaje de error
fun errorNombre(entrada: String): String? = when {
    entrada.isBlank() -> "El nombre es obligatorio."
    !esNombreValido(entrada.trim()) -> "Solo letras y espacios (mínimo 2 letras)."
    else -> null
}

fun errorCorreo(entrada: String): String? = when {
    entrada.isBlank() -> "El correo es obligatorio."
    !esCorreoValido(entrada) -> "Formato inválido. Ejemplo: nombre@dominio.com"
    else -> null
}

fun errorTelefono(entrada: String): String? = when {
    entrada.isBlank() -> "El teléfono es obligatorio."
    formatearTelefono(entrada) == null -> "Móvil chileno inválido. Ejemplo: +56 9 1234 1234"
    else -> null
}
