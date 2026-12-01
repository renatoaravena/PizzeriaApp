package com.pizzeria.app.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Producto
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.data.repository.ResumenPizzeria
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// cargando indica si se muestra la barra, progreso va de 0f a 1f
data class EstadoCarga(
    val cargando: Boolean = false,
    val mensaje: String = "",
    val progreso: Float = 0f
)

class PizzeriaViewModel : ViewModel() {

    private val repo = PizzeriaRepository()

    private val _carga = MutableLiveData(EstadoCarga())
    val carga: LiveData<EstadoCarga> = _carga

    private val _datosListos = MutableLiveData(false)
    val datosListos: LiveData<Boolean> = _datosListos

    private val _resumen = MutableLiveData(ResumenPizzeria.VACIO)
    val resumen: LiveData<ResumenPizzeria> = _resumen

    private val _clientes = MutableLiveData<List<Cliente>>(emptyList())
    val clientes: LiveData<List<Cliente>> = _clientes

    private val _menu = MutableLiveData<List<Producto>>(emptyList())
    val menu: LiveData<List<Producto>> = _menu

    private val _pedidos = MutableLiveData<List<Pedido>>(emptyList())
    val pedidos: LiveData<List<Pedido>> = _pedidos

    private val _inventario = MutableLiveData<Map<String, Int>>(emptyMap())
    val inventario: LiveData<Map<String, Int>> = _inventario

    // texto para el Snackbar, vuelve a null después de mostrarlo
    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    init {
        cargarDatos()
    }

    fun cargarDatos() {
        if (estaCargando()) return
        viewModelScope.launch {
            mostrarCarga("Cargando menú e inventario...", 0f)
            repo.cargarMenuEInventario()
            mostrarCarga("Cargando clientes...", 0.25f)
            repo.cargarClientesYRepartidores()
            mostrarCarga("Cargando pedidos...", 0.5f)
            repo.cargarPedidos()
            mostrarCarga("Generando resumen...", 0.75f)
            repo.generarResumen()
            terminarCarga()
            _datosListos.value = true
        }
    }

    fun generarResumen() {
        if (estaCargando()) return
        viewModelScope.launch {
            mostrarCarga("Contando clientes y pedidos...", 0f)
            repo.contarRegistros()
            mostrarCarga("Calculando ventas del día...", 0.33f)
            repo.calcularVentas()
            mostrarCarga("Generando resumen...", 0.66f)
            repo.generarResumen()
            terminarCarga()
            _mensaje.value = "Resumen actualizado"
        }
    }

    fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String, alTerminar: () -> Unit) {
        if (estaCargando()) return
        viewModelScope.launch {
            mostrarCarga("Guardando cliente...", 0.3f)
            when (val resultado = repo.registrarCliente(nombre, telefono, correo, direccion)) {
                is Resultado.Exito -> {
                    mostrarCarga("Actualizando resumen...", 0.7f)
                    repo.generarResumen()
                    terminarCarga()
                    val registro = resultado.valor
                    _mensaje.value = if (registro.esNuevo) "Cliente ${registro.cliente.nombre} registrado"
                    else "${registro.cliente.nombre} ya estaba registrado"
                    alTerminar()
                }
                is Resultado.Error -> {
                    terminarCarga()
                    _mensaje.value = resultado.mensaje
                }
            }
        }
    }

    fun confirmarPedido(cliente: Cliente, cantidades: Map<Producto, Int>, notas: String, alTerminar: () -> Unit) {
        if (estaCargando()) return
        // el repositorio recibe un elemento por unidad (2 Pepperoni = 2 elementos)
        val productos = cantidades.flatMap { (producto, cantidad) -> List(cantidad) { producto } }

        viewModelScope.launch {
            mostrarCarga("Verificando inventario...", 0f)
            val faltantes = repo.verificarStock(productos).filter { !it.suficiente }
            if (faltantes.isNotEmpty()) {
                terminarCarga()
                _mensaje.value = "Pedido rechazado, falta: " + faltantes.joinToString { "${it.nombre} (${it.falta})" }
                return@launch
            }

            mostrarCarga("Calculando totales y asignando repartidor...", 0.4f)
            when (val resultado = repo.confirmarPedido(cliente, productos, notas)) {
                is Resultado.Exito -> {
                    mostrarCarga("Actualizando resumen...", 0.8f)
                    repo.generarResumen()
                    terminarCarga()
                    _mensaje.value = "Pedido N°${resultado.valor.pedido.id} confirmado"
                    alTerminar()
                }
                is Resultado.Error -> {
                    terminarCarga()
                    _mensaje.value = resultado.mensaje
                }
            }
        }
    }

    fun avanzarEstado(pedido: Pedido) {
        if (estaCargando()) return
        viewModelScope.launch {
            mostrarCarga("Actualizando pedido N°${pedido.id}...", 0.5f)
            val resultado = repo.avanzarEstado(pedido.id)
            terminarCarga()
            _mensaje.value = when (resultado) {
                is Resultado.Exito -> resultado.valor
                is Resultado.Error -> resultado.mensaje
            }
        }
    }

    fun reabastecer(ingrediente: String) {
        if (estaCargando()) return
        viewModelScope.launch {
            mostrarCarga("Reabasteciendo $ingrediente...", 0.5f)
            repo.reabastecerIngrediente(ingrediente, 5)
            terminarCarga()
            _mensaje.value = "Se agregaron 5 unidades de $ingrediente"
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    private fun estaCargando() = _carga.value?.cargando == true

    private fun mostrarCarga(mensaje: String, progreso: Float) {
        _carga.value = EstadoCarga(true, mensaje, progreso)
    }

    // deja la barra al 100% por 300 ms, refresca los LiveData y oculta la carga
    private suspend fun terminarCarga() {
        _carga.value = EstadoCarga(true, "Listo", 1f)
        actualizarDatos()
        delay(300)
        _carga.value = EstadoCarga(false, "Listo", 1f)
    }

    private fun actualizarDatos() {
        _clientes.value = repo.obtenerClientes()
        _menu.value = repo.obtenerMenu()
        _pedidos.value = repo.obtenerPedidos()
        _inventario.value = repo.obtenerInventario()
        _resumen.value = repo.resumenActual()
    }
}
