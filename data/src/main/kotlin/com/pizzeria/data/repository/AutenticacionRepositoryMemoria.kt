package com.pizzeria.data.repository

import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Cuenta
import com.pizzeria.data.model.Rol
import com.pizzeria.data.model.Sesion
import com.pizzeria.utils.Resultado
import com.pizzeria.utils.contrasenaCoincide
import com.pizzeria.utils.errorContrasena
import com.pizzeria.utils.errorCorreo
import com.pizzeria.utils.generarCodigoVerificacion
import com.pizzeria.utils.generarSal
import com.pizzeria.utils.hashContrasena
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val MAX_INTENTOS = 3
const val BLOQUEO_MS = 30_000L
const val VIGENCIA_CODIGO_MS = 10 * 60_000L
const val MAX_INTENTOS_CODIGO = 3

// Las cuentas de clientes salen de la lista de clientes: un cliente nuevo puede crear su contraseña
// con el mismo proceso de recuperación.
class AutenticacionRepositoryMemoria(
    private val clientes: () -> List<Cliente>,
    private val retardoMs: Long = 300L,
    private val reloj: () -> Long = System::currentTimeMillis
) : AutenticacionRepository {

    private class CodigoPendiente(val codigo: String, val venceEn: Long, var intentos: Int = 0)

    private val bloqueo = Any()
    private val cuentas = mutableMapOf<String, Cuenta>()
    private val codigos = mutableMapOf<String, CodigoPendiente>()

    private val _sesion = MutableStateFlow<Sesion?>(null)
    override val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()

    init {
        DatosIniciales.cuentas().forEach { inicial ->
            val cuenta = Cuenta(inicial.correo, inicial.nombre, inicial.rol, inicial.clienteId)
            inicial.contrasena?.let { clave ->
                val sal = generarSal()
                cuenta.sal = sal
                cuenta.hash = hashContrasena(clave, sal)
            }
            cuentas[inicial.correo] = cuenta
        }
    }

    // busca la cuenta; si es de un cliente revisa que siga registrado y sigue su correo si lo cambió
    private fun buscarCuenta(correo: String): Cuenta? {
        val clave = correo.trim().lowercase()
        val cuenta = cuentas[clave]
        if (cuenta != null && cuenta.rol == Rol.PERSONAL) return cuenta

        val cliente = clientes().find { it.correo == clave }
        if (cliente == null) {
            cuentas.remove(clave)
            return null
        }
        if (cuenta != null && cuenta.clienteId == cliente.id) return cuenta

        val anterior = cuentas.entries.find { it.value.clienteId == cliente.id }
        anterior?.let { cuentas.remove(it.key) }
        return Cuenta(clave, cliente.nombre, Rol.CLIENTE, cliente.id, anterior?.value?.hash, anterior?.value?.sal)
            .also { cuentas[clave] = it }
    }

    override suspend fun iniciarSesion(correo: String, contrasena: String): Resultado<Sesion> {
        errorCorreo(correo)?.let { return Resultado.Error(it) }
        if (contrasena.isBlank()) return Resultado.Error("Ingresa tu contraseña.")
        delay(retardoMs)

        val resultado = synchronized(bloqueo) {
            val cuenta = buscarCuenta(correo)
                ?: return@synchronized Resultado.Error(MENSAJE_CREDENCIALES)
            val ahora = reloj()
            if (cuenta.bloqueadaHasta > ahora) {
                val segundos = (cuenta.bloqueadaHasta - ahora + 999) / 1000
                return@synchronized Resultado.Error("Cuenta bloqueada por intentos fallidos. Intenta en $segundos segundos.")
            }
            if (!cuenta.tieneContrasena) {
                return@synchronized Resultado.Error("Tu cuenta aún no tiene contraseña. Créala con \"¿Olvidaste tu contraseña?\".")
            }
            if (!contrasenaCoincide(contrasena, cuenta.sal!!, cuenta.hash!!)) {
                cuenta.intentosFallidos++
                if (cuenta.intentosFallidos >= MAX_INTENTOS) {
                    cuenta.intentosFallidos = 0
                    cuenta.bloqueadaHasta = ahora + BLOQUEO_MS
                    return@synchronized Resultado.Error("Demasiados intentos fallidos. La cuenta queda bloqueada por ${BLOQUEO_MS / 1000} segundos.")
                }
                val restantes = MAX_INTENTOS - cuenta.intentosFallidos
                return@synchronized Resultado.Error("$MENSAJE_CREDENCIALES Te quedan $restantes intentos.")
            }
            cuenta.intentosFallidos = 0
            val nombre = if (cuenta.rol == Rol.CLIENTE) clientes().find { it.id == cuenta.clienteId }?.nombre ?: cuenta.nombre else cuenta.nombre
            Resultado.Exito(Sesion(cuenta.correo, nombre, cuenta.rol, cuenta.clienteId))
        }
        if (resultado is Resultado.Exito) _sesion.value = resultado.valor
        return resultado
    }

    override suspend fun solicitarCodigo(correo: String): Resultado<String?> {
        errorCorreo(correo)?.let { return Resultado.Error(it) }
        delay(retardoMs)
        return synchronized(bloqueo) {
            val cuenta = buscarCuenta(correo) ?: return@synchronized Resultado.Exito(null)
            val codigo = generarCodigoVerificacion()
            codigos[cuenta.correo] = CodigoPendiente(codigo, reloj() + VIGENCIA_CODIGO_MS)
            Resultado.Exito(codigo)
        }
    }

    override suspend fun restablecerContrasena(
        correo: String,
        codigo: String,
        nueva: String,
        confirmacion: String
    ): Resultado<String> {
        errorContrasena(nueva)?.let { return Resultado.Error(it) }
        if (nueva != confirmacion) return Resultado.Error("Las contraseñas no coinciden.")
        delay(retardoMs)

        return synchronized(bloqueo) {
            val clave = correo.trim().lowercase()
            val pendiente = codigos[clave]
                ?: return@synchronized Resultado.Error("Primero solicita un código de verificación.")
            if (reloj() > pendiente.venceEn) {
                codigos.remove(clave)
                return@synchronized Resultado.Error("El código venció. Solicita uno nuevo.")
            }
            if (pendiente.codigo != codigo.trim()) {
                pendiente.intentos++
                if (pendiente.intentos >= MAX_INTENTOS_CODIGO) {
                    codigos.remove(clave)
                    return@synchronized Resultado.Error("Código incorrecto demasiadas veces. Solicita uno nuevo.")
                }
                return@synchronized Resultado.Error("Código incorrecto. Te quedan ${MAX_INTENTOS_CODIGO - pendiente.intentos} intentos.")
            }
            val cuenta = buscarCuenta(clave)
                ?: return@synchronized Resultado.Error("La cuenta ya no existe.")
            val sal = generarSal()
            cuenta.sal = sal
            cuenta.hash = hashContrasena(nueva, sal)
            cuenta.intentosFallidos = 0
            cuenta.bloqueadaHasta = 0L
            codigos.remove(clave)
            Resultado.Exito("Contraseña actualizada. Ya puedes iniciar sesión.")
        }
    }

    override fun cerrarSesion() {
        _sesion.value = null
    }

    private companion object {
        // mismo mensaje si el correo no existe o la clave es incorrecta, para no revelar cuentas
        const val MENSAJE_CREDENCIALES = "Correo o contraseña incorrectos."
    }
}
