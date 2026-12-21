package com.pizzeria.app.activity

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.ui.theme.PizzeriaAppTheme
import com.pizzeria.data.model.Rol
import com.pizzeria.data.model.Sesion

// íconos de la barra de estado en blanco porque la barra superior es azul
fun ComponentActivity.mostrarContenido(contenido: @Composable () -> Unit) {
    transicionFundido()
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContent { PizzeriaAppTheme(content = contenido) }
}

// desde Android 14 la transición se declara una vez por Activity, al abrir y al cerrar
fun Activity.transicionFundido() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, android.R.anim.fade_in, android.R.anim.fade_out)
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, android.R.anim.fade_in, android.R.anim.fade_out)
    }
}

val Activity.sesionActual: Sesion?
    get() = (application as PizzeriaApplication).autenticacion.sesion.value

// Si no hay sesión o el rol no corresponde, vuelve al ingreso y cierra la pantalla
fun Activity.exigirSesion(rol: Rol): Boolean {
    if (sesionActual?.rol == rol) return true
    irAlIngreso()
    return false
}

fun Activity.irAlIngreso(pedidoPendiente: Int? = null) {
    startActivity(
        LoginActivity.crearIntent(this, pedidoPendiente)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )
    finish()
}
