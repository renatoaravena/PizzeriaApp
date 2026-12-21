package com.pizzeria.app

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pizzeria.app.activity.LoginActivity
import com.pizzeria.app.activity.MainActivity
import com.pizzeria.app.activity.PedidosActivity
import com.pizzeria.app.activity.PortalClienteActivity
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccesoUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun preparar() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        Sesiones.cerrar()
        Intents.init()
    }

    @After
    fun terminar() {
        Intents.release()
        Sesiones.cerrar()
    }

    private fun ingresar(correo: String, contrasena: String) {
        compose.onNodeWithTag("correo").performTextInput(correo)
        compose.onNodeWithTag("contrasena").performTextInput(contrasena)
        compose.onNode(hasText("Ingresar") and hasClickAction()).performClick()
    }

    @Test
    fun elPersonalIngresaAlPanel() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            compose.onNode(hasText("Ingresar") and hasClickAction()).assertIsNotEnabled()
            ingresar("caja@pizzeria.cl", "Caja2026")
            compose.waitUntil(5_000) { runCatching { intended(hasComponent(MainActivity::class.java.name)) }.isSuccess }
        }
    }

    @Test
    fun elClienteIngresaASuPortal() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            ingresar("diego.fuentes@correo.cl", "Cliente2026")
            compose.waitUntil(5_000) { runCatching { intended(hasComponent(PortalClienteActivity::class.java.name)) }.isSuccess }
        }
    }

    @Test
    fun unaClaveIncorrectaMuestraElErrorSinRevelarLaCuenta() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            ingresar("nadie@correo.cl", "Mala12345")
            compose.waitUntil(5_000) {
                compose.onAllNodes(hasText("Correo o contraseña incorrectos.")).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("errorAcceso").assertIsDisplayed()
        }
    }

    @Test
    fun laRecuperacionAvanzaPorPasos() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            compose.onNodeWithText("¿Olvidaste tu contraseña?").performClick()
            compose.onNodeWithText("Recuperar contraseña").assertIsDisplayed()
            compose.onNodeWithTag("correo").performTextInput("valentina.soto@correo.cl")
            compose.onNodeWithText("Enviar código").assertIsEnabled().performClick()

            compose.waitUntil(5_000) { compose.onAllNodes(hasText("Nueva contraseña")).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("nueva").performTextInput("corta")
            compose.onNodeWithText("Debe tener al menos 8 caracteres.").assertIsDisplayed()
            compose.onNodeWithText("Guardar contraseña").assertIsNotEnabled()

            compose.onNodeWithText("Volver al ingreso").performClick()
            compose.onNodeWithText("Iniciar sesión").assertIsDisplayed()
        }
    }

    @Test
    fun sinSesionLasPantallasInternasVuelvenAlIngreso() {
        ActivityScenario.launch(PedidosActivity::class.java).use {
            intended(hasComponent(LoginActivity::class.java.name))
        }
    }
}
