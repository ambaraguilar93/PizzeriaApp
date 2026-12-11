package com.miempresa.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.BarraSuperior
import com.miempresa.pizzeriaapp.view.PantallaRepartidores
import com.miempresa.pizzeriaapp.viewmodel.EstadoRepartidores
import com.miempresa.pizzeriaapp.viewmodel.Pantalla
import com.miempresa.pizzeriaapp.viewmodel.RepartidoresViewModel

// Activity de seguimiento de repartidores.
class RepartidoresActivity : ComponentActivity() {

    private val viewModel: RepartidoresViewModel by viewModels { repartidoresViewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                val estado by viewModel.estado.observeAsState(EstadoRepartidores())

                Scaffold(
                    topBar = {
                        BarraSuperior(
                            pantalla = Pantalla.REPARTIDORES,
                            alVolver = { finish() },
                            alNavegar = { destino ->
                                startActivity(intentPara(this, destino))
                                finish()
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedVisibility(
                            visible = !estado.cargando,
                            enter = fadeIn(animationSpec = tween(500)),
                            exit = fadeOut(animationSpec = tween(300))
                        ) {
                            PantallaRepartidores(repartos = estado.repartos, mensaje = estado.mensaje)
                        }
                        AnimatedVisibility(
                            visible = estado.cargando,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            IndicadorCarga(Pantalla.REPARTIDORES.mensajeCarga)
                        }
                    }
                }
            }
        }
    }

    // Al volver a esta pantalla, los pedidos pueden haber cambiado
    // (más adelante, el Service los marcará como entregados en segundo plano).
    override fun onRestart() {
        super.onRestart()
        viewModel.cargar()
    }
}