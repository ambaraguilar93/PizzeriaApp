package com.miempresa.pizzeriaapp.componentes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

// Escucha los cambios de red y avisa solo cuando se conecta o se desconecta el Wi-Fi.
class ReceptorWifi(
    private val alCambiar: (conectado: Boolean) -> Unit
) : BroadcastReceiver() {

    // Estado conocido del Wi-Fi. Se toma al registrar el receptor.
    private var ultimoEstado = false

    // Se llama justo antes de registrar: así sabemos desde dónde partimos.
    fun tomarEstadoInicial(context: Context) {
        ultimoEstado = hayWifi(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val conectado = hayWifi(context)
        Log.d(TAG, "Aviso recibido: ${intent.action} | Wi-Fi conectado = $conectado")

        if (conectado != ultimoEstado) {
            ultimoEstado = conectado
            alCambiar(conectado)
        }
    }

    companion object {
        private const val TAG = "ReceptorWifi"

        // Filtro con los dos avisos del sistema que nos interesan:
        // cambio de conexión y encendido/apagado del Wi-Fi.
        @Suppress("DEPRECATION") // CONNECTIVITY_ACTION sigue funcionando en receptores registrados en código.
        fun filtro() = IntentFilter().apply {
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        }

        // Revisa si hay alguna red Wi-Fi conectada (no solo la activa, que puede tardar en cambiar).
        @Suppress("DEPRECATION")
        fun hayWifi(context: Context): Boolean {
            val conectividad = context.getSystemService(ConnectivityManager::class.java)
            return conectividad.allNetworks.any { red ->
                conectividad.getNetworkCapabilities(red)
                    ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            }
        }
    }
}

// Registra el receptor mientras la Activity está visible (onStart) y lo quita al ocultarse (onStop).
fun ComponentActivity.escucharWifi(alCambiar: (conectado: Boolean) -> Unit) {
    val receptor = ReceptorWifi(alCambiar)
    val activity = this

    lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            receptor.tomarEstadoInicial(activity)
            ContextCompat.registerReceiver(
                activity, receptor, ReceptorWifi.filtro(), ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }

        override fun onStop(owner: LifecycleOwner) {
            activity.unregisterReceiver(receptor)
        }
    })
}