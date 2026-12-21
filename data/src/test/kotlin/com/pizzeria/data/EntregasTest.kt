package com.pizzeria.data

import com.pizzeria.data.logic.errorEntrega
import com.pizzeria.data.logic.momentoRecordatorio
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.TipoEntrega
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class EntregasTest {

    private val conDireccion = Cliente(1, "Diego Fuentes", "+56 9 2345 6789", "diego@correo.cl", "Av. Los Leones 123")
    private val sinDireccion = Cliente(2, "Camila Rojas", "+56 9 1234 5678", "camila@correo.cl", Cliente.DIRECCION_RETIRO)
    private val ahora = LocalDateTime.of(2026, 11, 10, 15, 0)

    @Test
    fun `la preferencia por defecto depende de la direccion`() {
        assertEquals(TipoEntrega.DOMICILIO, PreferenciaEntrega.para(conDireccion).tipo)
        assertEquals(TipoEntrega.RETIRO, PreferenciaEntrega.para(sinDireccion).tipo)
    }

    @Test
    fun `entrega valida`() {
        assertNull(errorEntrega(conDireccion, PreferenciaEntrega(TipoEntrega.DOMICILIO), ahora))
        assertNull(errorEntrega(conDireccion, PreferenciaEntrega(TipoEntrega.DOMICILIO, LocalTime.of(20, 0)), ahora))
    }

    @Test
    fun `entregas invalidas`() {
        assertNotNull(errorEntrega(sinDireccion, PreferenciaEntrega(TipoEntrega.DOMICILIO), ahora))
        assertNotNull(errorEntrega(conDireccion, PreferenciaEntrega(TipoEntrega.RETIRO, LocalTime.of(15, 5)), ahora))
        assertNotNull(errorEntrega(conDireccion, PreferenciaEntrega(TipoEntrega.RETIRO, LocalTime.of(10, 0)), ahora))
        assertNotNull(errorEntrega(conDireccion, PreferenciaEntrega(TipoEntrega.RETIRO, indicaciones = "x".repeat(101)), ahora))
    }

    @Test
    fun `el recordatorio llega 10 minutos antes`() {
        val entrega = PreferenciaEntrega(TipoEntrega.RETIRO, LocalTime.of(20, 0))
        assertEquals(LocalDateTime.of(2026, 11, 10, 19, 50), momentoRecordatorio(entrega, ahora))
        assertNull(momentoRecordatorio(PreferenciaEntrega(TipoEntrega.RETIRO), ahora))
    }
}
