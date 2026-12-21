package com.pizzeria.app

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pizzeria.app.ui.componentes.ANCHO_MAXIMO
import com.pizzeria.app.ui.componentes.PantallaPizzeria
import com.pizzeria.app.ui.pantallas.InicioScreen
import com.pizzeria.app.ui.pantallas.PedidosScreen
import com.pizzeria.app.ui.theme.PizzeriaAppTheme
import com.pizzeria.app.viewmodel.aUi
import com.pizzeria.data.logic.FiltroPedidos
import com.pizzeria.data.logic.contarPorEstado
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Las mismas pantallas dibujadas en teléfono vertical, teléfono horizontal y tablet
@RunWith(AndroidJUnit4::class)
class AdaptabilidadUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val repo = PizzeriaRepositoryMemoria(retardoMs = 0)
    private val resumen = repo.resumenActual().aUi()

    private fun mostrarInicio(tamano: DpSize) {
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(tamano)) {
                PizzeriaAppTheme {
                    PantallaPizzeria(titulo = "PizzeriaApp", onVolver = null) {
                        InicioScreen("Administración", resumen, {}, {}, {}, {}, {}, {})
                    }
                }
            }
        }
    }

    private fun comprobarAnchoYCentrado(tamano: DpSize) {
        val pantalla = compose.onNodeWithTag("pantalla").getBoundsInRoot()
        val contenido = compose.onNodeWithTag("contenido").getBoundsInRoot()
        val proporcionEsperada = minOf(1f, ANCHO_MAXIMO / tamano.width)

        assertEquals(proporcionEsperada, contenido.width / pantalla.width, 0.01f)
        val margenIzquierdo = contenido.left - pantalla.left
        val margenDerecho = pantalla.right - contenido.right
        assertEquals(margenIzquierdo.value, margenDerecho.value, 1f)
    }

    private fun comprobarBotonesAlcanzables() {
        listOf("Nuevo pedido", "Pedidos", "Clientes", "Repartidores", "Productos", "Registro de eventos").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun enTelefonoVerticalElContenidoUsaTodoElAncho() {
        val tamano = DpSize(360.dp, 640.dp)
        mostrarInicio(tamano)
        comprobarAnchoYCentrado(tamano)
        comprobarBotonesAlcanzables()
    }

    @Test
    fun enTelefonoHorizontalSePuedeLlegarATodosLosBotones() {
        val tamano = DpSize(780.dp, 360.dp)
        mostrarInicio(tamano)
        comprobarAnchoYCentrado(tamano)
        comprobarBotonesAlcanzables()
    }

    @Test
    fun enTabletElContenidoQuedaCentradoConAnchoMaximo() {
        val tamano = DpSize(1280.dp, 800.dp)
        mostrarInicio(tamano)
        comprobarAnchoYCentrado(tamano)
        compose.onNodeWithContentDescription("Logotipo de la pizzería").assertIsDisplayed()
        compose.onNodeWithText("Resumen del día").assertIsDisplayed()
    }

    @Test
    fun losFiltrosDePedidosCabenEnUnTelefonoAngosto() {
        val tamano = DpSize(320.dp, 640.dp)
        val pedidos = repo.obtenerPedidos()
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(tamano)) {
                PizzeriaAppTheme {
                    PantallaPizzeria(titulo = "Pedidos", onVolver = {}) {
                        PedidosScreen(pedidos.map { it.aUi() }, FiltroPedidos(), contarPorEstado(pedidos), false, {}, {}, {}, {}, {})
                    }
                }
            }
        }
        comprobarAnchoYCentrado(tamano)
        compose.onNodeWithTag("busqueda").assertIsDisplayed()
        compose.onNodeWithText("Orden: Más recientes").assertIsDisplayed()
    }
}
