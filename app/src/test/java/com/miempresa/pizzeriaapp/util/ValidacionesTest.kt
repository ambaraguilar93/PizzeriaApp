package com.miempresa.pizzeriaapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Reglas de la validación en tiempo real de los formularios.
class ValidacionesTest {

    @Test
    fun validarNombre_vacioMuestraQueFalta() {
        assertEquals("Ingresa el nombre.", validarNombre("   "))
    }

    @Test
    fun validarNombre_conNumerosOMuyCortoNoEsValido() {
        assertEquals("Solo letras y espacios (mínimo 2).", validarNombre("Ana2"))
        assertEquals("Solo letras y espacios (mínimo 2).", validarNombre("A"))
    }

    @Test
    fun validarNombre_conTildesEsValido() {
        assertNull(validarNombre("Matías Muñoz"))
    }

    @Test
    fun validarTelefono_aceptaDiezDigitosConOSinFormato() {
        assertNull(validarTelefono("9876543210"))
        assertNull(validarTelefono("+56 (987) 654-3210"))
    }

    @Test
    fun validarTelefono_incompletoMuestraElFormatoEsperado() {
        assertEquals("Debe tener 10 dígitos, ej: 9876543210.", validarTelefono("98765"))
    }

    @Test
    fun validarCorreo_sinDominioNoEsValido() {
        assertEquals("Formato: nombre@correo.cl", validarCorreo("camila@"))
        assertNull(validarCorreo("camila@correo.cl"))
    }

    @Test
    fun validarDireccion_soloEspaciosNoEsValida() {
        assertEquals("Ingresa la dirección.", validarDireccion("  "))
        assertNull(validarDireccion("Av. Providencia 1234"))
    }
}