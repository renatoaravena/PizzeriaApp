package com.pizzeria.app

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pizzeria.app.activity.ClientesActivity
import com.pizzeria.app.activity.NuevoPedidoActivity
import com.pizzeria.app.viewmodel.NuevoPedidoViewModel
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Validaciones en tiempo real de los formularios y conservación del estado al girar
@RunWith(AndroidJUnit4::class)
class FormulariosUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Before
    fun iniciarSesion() = Sesiones.personal()

    @Test
    fun elPedidoSeHabilitaSoloConDatosValidos() {
        ActivityScenario.launch(NuevoPedidoActivity::class.java).use {
            val confirmar = compose.onNodeWithText("Confirmar pedido")
            confirmar.performScrollTo().assertIsNotEnabled()

            compose.onAllNodesWithText("+")[0].performScrollTo().performClick()
            compose.onNodeWithText("Total").performScrollTo().assertIsDisplayed()
            confirmar.assertIsNotEnabled()

            compose.onNodeWithText("Cliente").performScrollTo().performClick()
            compose.onNodeWithText("Camila Rojas").performClick()
            confirmar.performScrollTo().assertIsEnabled()

            compose.onNodeWithTag("notas").performScrollTo().performTextInput("a".repeat(NuevoPedidoViewModel.MAX_NOTAS + 1))
            compose.onNodeWithText("Máximo ${NuevoPedidoViewModel.MAX_NOTAS} caracteres").assertIsDisplayed()
            confirmar.performScrollTo().assertIsNotEnabled()
        }
    }

    @Test
    fun elRegistroDeClienteMuestraErroresAlEscribir() {
        ActivityScenario.launch(ClientesActivity::class.java).use {
            val campos = compose.onAllNodes(hasSetTextAction())
            campos[0].performTextInput("J4")
            compose.onNodeWithText("Solo letras y espacios (mínimo 2 letras).").assertIsDisplayed()

            campos[1].performTextInput("987654321")
            compose.onNode(hasText("Se guardará como +56 9 8765 4321")).assertIsDisplayed()

            compose.onNode(hasText("Registrar cliente") and hasClickAction()).assertIsNotEnabled()
        }
    }

    @Test
    fun elFormularioConservaLosDatosAlGirarLaPantalla() {
        ActivityScenario.launch(NuevoPedidoActivity::class.java).use { escenario ->
            compose.onNodeWithText("Cliente").performClick()
            compose.onNodeWithText("Camila Rojas").performClick()
            compose.onAllNodesWithText("+")[0].performScrollTo().performClick()

            try {
                escenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
                compose.waitUntil(5_000) {
                    var orientacion = 0
                    escenario.onActivity { orientacion = it.resources.configuration.orientation }
                    orientacion == Configuration.ORIENTATION_LANDSCAPE
                }
                compose.onNodeWithText("Camila Rojas").assertIsDisplayed()
                compose.onNodeWithText("Confirmar pedido").performScrollTo().assertIsEnabled()
            } finally {
                escenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            }
        }
    }
}
