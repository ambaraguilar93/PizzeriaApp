package com.miempresa.pizzeriaapp.componentes

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.miempresa.pizzeriaapp.Dependencias
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Servicio en primer plano que simula el viaje del repartidor y avisa automáticamente
// cuando el pedido está por llegar y cuando llegó (condiciones 2 y 3).
class ServicioEntrega : Service() {

    // Corrutinas del servicio.
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Repartos en curso.
    private val repartos = mutableMapOf<Int, Job>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Notificaciones.crearCanal(this)

        val idPedido = intent?.getIntExtra(EXTRA_ID_PEDIDO, SIN_PEDIDO) ?: SIN_PEDIDO
        val cliente = intent?.getStringExtra(EXTRA_CLIENTE).orEmpty()
        val repartidor = intent?.getStringExtra(EXTRA_REPARTIDOR).orEmpty()

        if (idPedido != SIN_PEDIDO && idPedido !in repartos) {
            iniciarReparto(idPedido, cliente, repartidor)
        }

        ServiceCompat.startForeground(
            this,
            ID_NOTIFICACION_SERVICIO,
            notificacionServicio(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        detenerSiNoHayRepartos()

        return START_NOT_STICKY
    }

    private fun iniciarReparto(idPedido: Int, cliente: String, repartidor: String) {
        Notificaciones.mostrar(
            this, idPedido,
            "Pedido N° $idPedido va en camino",
            "$repartidor lo lleva a $cliente."
        )
        repartos[idPedido] = alcance.launch {
            // Condición 2: al 70 % del trayecto se avisa que el pedido está por llegar.
            delay(TIEMPO_AVISO_CERCA_MS)
            if (sigueEnCamino(idPedido)) {
                Notificaciones.mostrar(
                    this@ServicioEntrega, idPedido,
                    "Tu pedido N° $idPedido está por llegar",
                    "$repartidor llegará en unos minutos. ¡Prepárate, $cliente!"
                )
                Dependencias.pedidoRepositorio.registrarEvento(
                    idPedido, "Aviso automático: el repartidor está por llegar"
                )
            }

            // Condición 3: al completar el trayecto, el repartidor llegó a destino.
            delay(DURACION_REPARTO_MS - TIEMPO_AVISO_CERCA_MS)
            if (sigueEnCamino(idPedido)) {
                Notificaciones.mostrar(
                    this@ServicioEntrega, idPedido,
                    "Pedido N° $idPedido llegó a destino",
                    "$repartidor está con $cliente. Marca la entrega en la app."
                )
                Dependencias.pedidoRepositorio.registrarEvento(
                    idPedido, "Aviso automático: el repartidor llegó a destino"
                )
            }

            repartos.remove(idPedido)
            Notificaciones.mostrar(this@ServicioEntrega, ID_NOTIFICACION_SERVICIO, notificacionServicio())
            detenerSiNoHayRepartos()
        }
    }

    // Si el pedido ya se marcó como entregado (o se eliminó), no se envían más avisos.
    private suspend fun sigueEnCamino(idPedido: Int): Boolean =
        when (val resultado = Dependencias.pedidoRepositorio.obtenerPedidos()) {
            is Resultado.Exito -> resultado.valor.any { it.id == idPedido && it.estado == EstadoPedido.EN_CAMINO }
            is Resultado.Error -> false
        }

    // Notificación fija del servicio, obligatoria mientras está en primer plano.
    private fun notificacionServicio() = Notificaciones.construir(
        this,
        "Repartos en curso",
        "${repartos.size} pedido(s) en camino",
        enCurso = true
    )

    private fun detenerSiNoHayRepartos() {
        if (repartos.isEmpty()) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        alcance.cancel()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_ID_PEDIDO = "com.miempresa.pizzeriaapp.extra.ID_PEDIDO"
        private const val EXTRA_CLIENTE = "com.miempresa.pizzeriaapp.extra.CLIENTE"
        private const val EXTRA_REPARTIDOR = "com.miempresa.pizzeriaapp.extra.REPARTIDOR"
        private const val SIN_PEDIDO = -1
        private const val ID_NOTIFICACION_SERVICIO = 1000
        private const val DURACION_REPARTO_MS = 30_000L      // 30 s para la demostración
        private const val TIEMPO_AVISO_CERCA_MS = 21_000L    // 70 % del trayecto

        // Inicia el servicio con un intent explícito y los datos del pedido como extras.
        fun iniciar(context: Context, pedido: Pedido) {
            val intent = Intent(context, ServicioEntrega::class.java)
                .putExtra(EXTRA_ID_PEDIDO, pedido.id)
                .putExtra(EXTRA_CLIENTE, pedido.cliente.nombre)
                .putExtra(EXTRA_REPARTIDOR, pedido.repartidor?.nombre ?: "El repartidor")
            ContextCompat.startForegroundService(context, intent)
        }
    }
}