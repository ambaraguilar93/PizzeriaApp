package com.miempresa.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.PantallaRegistroCliente
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Test de UI.
// La validación en tiempo real del formulario de registro.
@RunWith(AndroidJUnit4::class)
class PantallaRegistroClienteTest {

    // Muestra un Composable aislado, sin abrir toda la app.
    @get:Rule
    val regla = createComposeRule()

    private var guardado: List<String>? = null

    @Before
    fun mostrarFormulario() {
        regla.setContent {
            PizzeriaAppTheme {
                PantallaRegistroCliente(
                    mensaje = null,
                    alGuardar = { nombre, direccion, telefono, correo, preferencias ->
                        guardado = listOf(nombre, direccion, telefono, correo, preferencias)
                    }
                )
            }
        }
    }

    @Test
    fun alAbrir_elBotonGuardarEstaDesactivado() {
        regla.onNodeWithText("Guardar cliente").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun telefonoIncompleto_muestraElErrorMientrasSeEscribe() {
        regla.onNodeWithText("Teléfono").performTextInput("98765")

        regla.onNodeWithText("Debe tener 10 dígitos, ej: 9876543210.").assertIsDisplayed()
        regla.onNodeWithText("Guardar cliente").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun datosValidos_activanElBotonYSeGuardan() {
        regla.onNodeWithText("Nombre").performTextInput("Ana Pérez")
        regla.onNodeWithText("Dirección").performTextInput("Av. Matta 100")
        regla.onNodeWithText("Teléfono").performTextInput("9123456789")
        regla.onNodeWithText("Correo").performTextInput("ana@correo.cl")
        regla.onNodeWithText("Preferencias de compra (opcional)").performScrollTo().performTextInput("Sin cebolla")

        regla.onNodeWithText("Guardar cliente").performScrollTo().assertIsEnabled().performClick()

        assertEquals(
            listOf("Ana Pérez", "Av. Matta 100", "9123456789", "ana@correo.cl", "Sin cebolla"),
            guardado
        )
    }
}