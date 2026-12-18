package com.miempresa.pizzeriaapp

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.miempresa.pizzeriaapp.viewmodel.ConsultaViewModel
import com.miempresa.pizzeriaapp.viewmodel.LoginViewModel
import com.miempresa.pizzeriaapp.viewmodel.MainViewModel
import com.miempresa.pizzeriaapp.viewmodel.RegistroViewModel
import com.miempresa.pizzeriaapp.viewmodel.RepartidoresViewModel

// Fábricas que le indican a Android cómo crear cada ViewModel con sus repositorios.
val mainViewModelFactory = viewModelFactory {
    initializer {
        MainViewModel(Dependencias.clienteRepositorio, Dependencias.pedidoRepositorio)
    }
}

val registroViewModelFactory = viewModelFactory {
    initializer {
        RegistroViewModel(
            Dependencias.clienteRepositorio,
            Dependencias.pedidoRepositorio,
            Dependencias.productoRepositorio
        )
    }
}

val consultaViewModelFactory = viewModelFactory {
    initializer {
        ConsultaViewModel(
            Dependencias.clienteRepositorio,
            Dependencias.pedidoRepositorio,
            Dependencias.productoRepositorio
        )
    }
}

val repartidoresViewModelFactory = viewModelFactory {
    initializer {
        RepartidoresViewModel(Dependencias.repartidorRepositorio, Dependencias.pedidoRepositorio)
    }
}

val loginViewModelFactory = viewModelFactory {
    initializer { LoginViewModel(Dependencias.autenticacionRepositorio) }
}
