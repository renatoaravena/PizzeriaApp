package com.pizzeria.app.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.net.toUri

// Intent explícito con transición de fundido
fun Context.abrir(destino: Class<out Activity>) {
    startActivity(Intent(this, destino))
    if (this is Activity && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}

// Intent implícito: el usuario elige la app (correo, mensajería, etc.)
fun Context.compartirTexto(asunto: String, texto: String) {
    val enviar = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, asunto)
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    iniciarSeguro(Intent.createChooser(enviar, asunto), "No hay una app para compartir")
}

// Intent implícito: abre el marcador con el número cargado
fun Context.llamar(telefono: String) {
    val marcar = Intent(Intent.ACTION_DIAL, "tel:${telefono.filter { it.isDigit() || it == '+' }}".toUri())
    iniciarSeguro(marcar, "No hay una app para llamar")
}

private fun Context.iniciarSeguro(intent: Intent, mensajeError: String) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, mensajeError, Toast.LENGTH_SHORT).show()
    }
}
