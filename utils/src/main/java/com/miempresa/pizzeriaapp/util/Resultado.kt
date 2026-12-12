package com.miempresa.pizzeriaapp.util

import kotlin.coroutines.cancellation.CancellationException

// Representa el resultado de una operación que puede fallar.
sealed class Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>()
    data class Error(val mensaje: String) : Resultado<Nothing>()
}

// Ejecuta una acción y convierte cualquier error en un Resultado.Error.
inline fun <T> ejecutarSeguro(accion: () -> T): Resultado<T> =
    try {
        Resultado.Exito(accion())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Resultado.Error(e.message ?: "Dato inválido.")
    } catch (e: IllegalStateException) {
        Resultado.Error(e.message ?: "Operación no permitida.")
    } catch (e: Exception) {
        Resultado.Error("No se pudo completar la operación. Intenta nuevamente.")
    }