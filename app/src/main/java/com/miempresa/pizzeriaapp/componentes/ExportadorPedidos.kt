package com.miempresa.pizzeriaapp.componentes

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.negocio.pedidosACsv
import android.net.Uri
import java.io.File

// Genera el CSV de pedidos y lo comparte mediante el Content Provider.
object ExportadorPedidos {

    private const val CARPETA = "exportaciones"
    private const val NOMBRE_ARCHIVO = "pedidos.csv"

    private fun autoridad(context: Context) = "${context.packageName}.archivos"

    fun generarArchivo(context: Context, pedidos: List<Pedido>): Uri {
        val carpeta = File(context.cacheDir, CARPETA).apply { mkdirs() }
        val archivo = File(carpeta, NOMBRE_ARCHIVO)
        archivo.writeText("\uFEFF" + pedidosACsv(pedidos))
        return FileProvider.getUriForFile(context, autoridad(context), archivo)
    }

    // (Intent implícito) el usuario elige la app.
    fun compartir(context: Context, pedidos: List<Pedido>) {
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, generarArchivo(context, pedidos))
            putExtra(Intent.EXTRA_SUBJECT, "Pedidos PizzeriaApp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(enviar, "Exportar pedidos"))
    }
}