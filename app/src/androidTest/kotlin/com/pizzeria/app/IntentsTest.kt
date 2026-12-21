package com.pizzeria.app

import android.Manifest
import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.net.toUri
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pizzeria.app.activity.ActividadActivity
import com.pizzeria.app.activity.ClientesActivity
import com.pizzeria.app.activity.DetallePedidoActivity
import com.pizzeria.app.activity.LoginActivity
import com.pizzeria.app.activity.MainActivity
import com.pizzeria.app.activity.PedidosActivity
import com.pizzeria.app.activity.RepartidoresActivity
import com.pizzeria.app.util.Enlaces
import org.hamcrest.Matchers.allOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IntentsTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun preparar() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        Sesiones.personal()
        Intents.init()
    }

    @After
    fun terminar() = Intents.release()

    @Test
    fun losBotonesDelInicioUsanIntentsExplicitos() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Pedidos").performScrollTo().performClick()
            intended(hasComponent(PedidosActivity::class.java.name))
            compose.onNodeWithText("Exportar").assertIsDisplayed()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Clientes").performScrollTo().performClick()
            intended(hasComponent(ClientesActivity::class.java.name))
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Repartidores").performScrollTo().performClick()
            intended(hasComponent(RepartidoresActivity::class.java.name))
            compose.onNodeWithText("Pedro Soto").assertIsDisplayed()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Registro de eventos").performScrollTo().performClick()
            intended(hasComponent(ActividadActivity::class.java.name))
            compose.onNodeWithText("Limpiar filtros").assertDoesNotExist()
        }
    }

    @Test
    fun salirCierraLaSesionYVuelveAlIngreso() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Salir").performClick()
            intended(hasComponent(LoginActivity::class.java.name))
        }
    }

    @Test
    fun elEnlaceDeConfirmacionAbreElDetalle() {
        val enlace = Intent(Intent.ACTION_VIEW, Enlaces.pedido(1001).toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
        val destinos = context.packageManager.queryIntentActivities(enlace, 0)
        assertEquals(DetallePedidoActivity::class.java.name, destinos.single().activityInfo.name)

        ActivityScenario.launch<DetallePedidoActivity>(enlace.setPackage(context.packageName)).use {
            compose.onNodeWithText("Pedido N°1001").assertIsDisplayed()
            compose.onNodeWithText("Camila Rojas").assertIsDisplayed()
        }
    }

    @Test
    fun elEnlaceSinSesionPideIngresarPrimero() {
        Sesiones.cerrar()
        val enlace = Intent(Intent.ACTION_VIEW, Enlaces.pedido(1001).toUri()).setPackage(context.packageName)
        ActivityScenario.launch<DetallePedidoActivity>(enlace).use {
            intended(allOf(hasComponent(LoginActivity::class.java.name), hasExtra("pedido_pendiente", 1001)))
        }
    }

    @Test
    fun compartirYLlamarUsanIntentsImplicitos() {
        intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(ActivityResult(Activity.RESULT_OK, null))
        intending(hasAction(Intent.ACTION_DIAL)).respondWith(ActivityResult(Activity.RESULT_OK, null))

        ActivityScenario.launch<DetallePedidoActivity>(DetallePedidoActivity.crearIntent(context, 1002)).use {
            compose.onNodeWithText("Compartir").performScrollTo().performClick()
            intended(
                allOf(
                    hasAction(Intent.ACTION_CHOOSER),
                    hasExtra(Intent.EXTRA_INTENT, allOf(hasAction(Intent.ACTION_SEND)))
                )
            )

            compose.onNodeWithText("Llamar").performScrollTo().performClick()
            intended(allOf(hasAction(Intent.ACTION_DIAL), hasData("tel:+56923456789")))
        }
    }

    @Test
    fun exportarComparteLosPedidosDelContentProvider() {
        intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(ActivityResult(Activity.RESULT_OK, null))

        ActivityScenario.launch(PedidosActivity::class.java).use {
            compose.onNodeWithText("Exportar").performClick()
            intended(hasAction(Intent.ACTION_CHOOSER))
        }
    }
}
