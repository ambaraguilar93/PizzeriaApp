package com.miempresa.pizzeriaapp.componentes

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.negocio.pedidosACsv
import java.io.File

// Genera el CSV de pedidos y lo comparte mediante el Content Provider (FileProvider).
object ExportadorPedidos {

    private const val CARPETA = "exportaciones"
    private const val NOMBRE_ARCHIVO = "pedidos.csv"

    // Misma autoridad que el <provider> del Manifest.
    private fun autoridad(context: Context) = "${context.packageName}.archivos"

    fun compartir(context: Context, pedidos: List<Pedido>) {
        // 1. Escribe el archivo en la caché privada de la app (otras apps no tienen acceso).
        val carpeta = File(context.cacheDir, CARPETA).apply { mkdirs() }
        val archivo = File(carpeta, NOMBRE_ARCHIVO)
        archivo.writeText("\uFEFF" + pedidosACsv(pedidos))

        // 2. El FileProvider entrega una URI content.
        val uri = FileProvider.getUriForFile(context, autoridad(context), archivo)

        // 3. Intent implícito: el usuario elige la app.
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Pedidos PizzeriaApp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(enviar, "Exportar pedidos"))
    }
}