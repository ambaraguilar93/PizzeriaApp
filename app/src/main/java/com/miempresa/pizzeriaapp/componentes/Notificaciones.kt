package com.miempresa.pizzeriaapp.componentes

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.miempresa.pizzeriaapp.R
import com.miempresa.pizzeriaapp.intentPara
import com.miempresa.pizzeriaapp.viewmodel.Pantalla

// Canal, permiso y construcción de las notificaciones de la app.
object Notificaciones {

    private const val CANAL_PEDIDOS = "pedidos"

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_PEDIDOS,
                "Pedidos y repartos",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Avisos sobre el estado de los pedidos" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }
    fun permisoConcedido(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    // Al tocar la notificación se abre el listado de pedidos.
    fun construir(context: Context, titulo: String, texto: String, enCurso: Boolean = false): Notification {
        val abrirPedidos = PendingIntent.getActivity(
            context,
            0,
            intentPara(context, Pantalla.PEDIDOS),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(context, CANAL_PEDIDOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setContentIntent(abrirPedidos)
            .setOngoing(enCurso)
            .setAutoCancel(!enCurso)
            .build()
    }

    // Muestra o reemplaza una notificación.
    @SuppressLint("MissingPermission") // el permiso se revisa en permisoConcedido()
    fun mostrar(context: Context, id: Int, notificacion: Notification) {
        if (!permisoConcedido(context)) return
        NotificationManagerCompat.from(context).notify(id, notificacion)
    }

    fun mostrar(context: Context, id: Int, titulo: String, texto: String) =
        mostrar(context, id, construir(context, titulo, texto))
}