package com.pizzeria.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.ui.PizzeriaApp
import com.pizzeria.app.ui.theme.PizzeriaAppTheme

// Carga el tema y la pantalla principal de la app
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                PizzeriaApp()
            }
        }
    }
}
