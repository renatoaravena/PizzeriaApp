package com.pizzeria.app

import com.pizzeria.app.viewmodel.TareasSegundoPlano
import java.time.LocalDateTime

// registra lo que los ViewModels piden en segundo plano
class TareasFalsas(private val notificacionesActivas: Boolean = true) : TareasSegundoPlano {
    val seguidos = mutableListOf<Int>()
    val avisos = mutableListOf<Int>()
    val recordatorios = mutableMapOf<Int, LocalDateTime?>()
    val alertasStock = mutableListOf<List<String>>()
    val promociones = mutableListOf<String>()
    val codigos = mutableMapOf<String, String>()

    override fun seguirEntrega(pedidoId: Int) {
        seguidos += pedidoId
    }

    override fun avisarEstado(pedidoId: Int) {
        avisos += pedidoId
    }

    override fun programarRecordatorios(pedidoId: Int, recordatorio: LocalDateTime?) {
        recordatorios[pedidoId] = recordatorio
    }

    override fun alertarStockBajo(ingredientes: List<String>) {
        alertasStock += ingredientes
    }

    override fun anunciarPromocion(nombre: String) {
        promociones += nombre
    }

    override fun enviarCodigo(correo: String, codigo: String): Boolean {
        codigos[correo] = codigo
        return notificacionesActivas
    }
}
