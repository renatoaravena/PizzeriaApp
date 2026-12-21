package com.pizzeria.utils

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private const val ITERACIONES = 12_000
private const val LARGO_CLAVE_BITS = 256
const val LARGO_MINIMO_CONTRASENA = 8

private val aleatorio = SecureRandom()

fun generarSal(): ByteArray = ByteArray(16).also(aleatorio::nextBytes)

// PBKDF2: la contraseña nunca se guarda en texto plano
fun hashContrasena(contrasena: String, sal: ByteArray): ByteArray {
    val especificacion = PBEKeySpec(contrasena.toCharArray(), sal, ITERACIONES, LARGO_CLAVE_BITS)
    return try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).encoded
    } finally {
        especificacion.clearPassword()
    }
}

// comparación en tiempo constante
fun contrasenaCoincide(contrasena: String, sal: ByteArray, hashGuardado: ByteArray): Boolean =
    MessageDigest.isEqual(hashContrasena(contrasena, sal), hashGuardado)

fun generarCodigoVerificacion(): String = (100_000 + aleatorio.nextInt(900_000)).toString()

fun errorContrasena(entrada: String): String? = when {
    entrada.isBlank() -> "La contraseña es obligatoria."
    entrada.length < LARGO_MINIMO_CONTRASENA -> "Debe tener al menos $LARGO_MINIMO_CONTRASENA caracteres."
    entrada.none { it.isLetter() } || entrada.none { it.isDigit() } -> "Debe combinar letras y números."
    else -> null
}
