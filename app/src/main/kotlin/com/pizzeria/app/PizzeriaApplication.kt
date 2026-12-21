package com.pizzeria.app

import android.app.Application
import com.pizzeria.app.provider.PedidosContrato
import com.pizzeria.app.receiver.ConectividadReceiver
import com.pizzeria.app.util.Notificaciones
import com.pizzeria.app.util.TareasAndroid
import com.pizzeria.app.viewmodel.TareasSegundoPlano
import com.pizzeria.app.worker.SincronizacionWorker
import com.pizzeria.data.repository.AutenticacionRepository
import com.pizzeria.data.repository.AutenticacionRepositoryMemoria
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

// Un solo repositorio para todas las Activities, el Service, los Workers, el Content Provider y el Receiver
class PizzeriaApplication : Application() {

    // lazy porque el Content Provider puede pedirlo antes de onCreate()
    val repositorio: PizzeriaRepository by lazy { PizzeriaRepositoryMemoria() }

    val autenticacion: AutenticacionRepository by lazy {
        AutenticacionRepositoryMemoria(clientes = { repositorio.obtenerClientes() })
    }

    val tareas: TareasSegundoPlano by lazy { TareasAndroid(this) }

    private val scope = MainScope()

    override fun onCreate() {
        super.onCreate()
        Notificaciones.crearCanales(this)
        ConectividadReceiver.registrar(this)
        SincronizacionWorker.programar(this)

        // el usuario conectado queda como autor de lo que se registra en el historial
        scope.launch {
            autenticacion.sesion.collect { repositorio.establecerOperador(it?.nombre) }
        }

        // avisa a las apps que observan el Content Provider cuando cambian los pedidos
        scope.launch {
            repositorio.version.drop(1).collect {
                contentResolver.notifyChange(PedidosContrato.CONTENT_URI, null)
            }
        }
    }
}
