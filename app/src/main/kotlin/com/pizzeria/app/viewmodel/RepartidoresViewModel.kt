package com.pizzeria.app.viewmodel

import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.repository.PizzeriaRepository
import kotlinx.coroutines.flow.StateFlow

// Seguimiento de repartidores: quién está libre y qué pedido lleva cada uno
class RepartidoresViewModel(repo: PizzeriaRepository) : BaseViewModel() {

    val repartidores: StateFlow<List<RepartidorUi>> = repo.observar {
        val enCamino = obtenerPedidos().filter { it.estado == EstadoPedido.EN_CAMINO }
        obtenerRepartidores()
            .sortedBy { it.distanciaKm }
            .map { repartidor -> repartidor.aUi(enCamino.find { it.repartidor == repartidor }) }
    }
}
