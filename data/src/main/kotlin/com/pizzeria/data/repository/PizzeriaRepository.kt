package com.pizzeria.data.repository

import com.pizzeria.data.logic.EstadoIngrediente
import com.pizzeria.data.model.Actividad
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Repartidor
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.flow.StateFlow

// Contrato que usan los ViewModels y los componentes de Android, así no dependen de la implementación
interface PizzeriaRepository {

    // aumenta con cada cambio para que quien observe vuelva a leer los datos
    val version: StateFlow<Int>

    fun obtenerMenu(): List<Producto>
    fun obtenerInventario(): Map<String, Int>
    fun obtenerClientes(): List<Cliente>
    fun buscarCliente(id: Int): Cliente?
    fun obtenerRepartidores(): List<Repartidor>
    fun obtenerPedidos(): List<Pedido>
    fun buscarPedido(id: Int): Pedido?
    fun pedidosDeCliente(clienteId: Int): List<Pedido>
    fun obtenerActividades(): List<Actividad>
    fun actividadesDePedido(pedidoId: Int): List<Actividad>
    fun resumenActual(): ResumenPizzeria
    fun verificarStock(productos: List<Producto>): List<EstadoIngrediente>

    suspend fun registrarCliente(datos: DatosCliente): Resultado<RegistroCliente>
    suspend fun actualizarCliente(id: Int, datos: DatosCliente): Resultado<Cliente>
    suspend fun eliminarCliente(id: Int): Resultado<String>

    suspend fun confirmarPedido(
        cliente: Cliente,
        productos: List<Producto>,
        notas: String?,
        entrega: PreferenciaEntrega = PreferenciaEntrega.para(cliente)
    ): Resultado<PedidoConfirmado>
    suspend fun actualizarPedido(pedidoId: Int, notas: String?, entrega: PreferenciaEntrega): Resultado<String>
    // automatico = lo hizo el seguimiento de entregas, no una persona
    suspend fun avanzarEstado(pedidoId: Int, automatico: Boolean = false): Resultado<String>
    suspend fun cancelarPedido(pedidoId: Int): Resultado<String>
    suspend fun eliminarPedido(pedidoId: Int): Resultado<String>
    suspend fun reabastecerIngrediente(ingrediente: String, cantidad: Int): Resultado<Int>

    suspend fun agregarNota(pedidoId: Int, texto: String): Resultado<Actividad>
    suspend fun editarNota(actividadId: Int, texto: String): Resultado<Actividad>
    suspend fun eliminarNota(actividadId: Int): Resultado<String>

    // eventos del sistema: sesiones, notificaciones, sincronización
    fun registrarActividad(tipo: TipoActividad, descripcion: String, pedidoId: Int? = null, clienteId: Int? = null)

    // avance del repartidor (0 a 1) para el seguimiento en tiempo real
    fun actualizarProgreso(pedidoId: Int, progreso: Float)

    // nombre que queda como autor en el historial
    fun establecerOperador(nombre: String?)

    // retorna cuántos pedidos activos se sincronizaron
    fun sincronizar(): Int
}
