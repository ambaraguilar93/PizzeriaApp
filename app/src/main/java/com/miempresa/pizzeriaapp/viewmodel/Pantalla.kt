package com.miempresa.pizzeriaapp.viewmodel

// Pantallas de la app.
// Cada una tiene su título y el mensaje que se muestra mientras carga sus datos.
enum class Pantalla(val titulo: String, val mensajeCarga: String) {
    INICIO("PizzeriaApp", "Cargando resumen…"),
    CLIENTES("Clientes", "Cargando clientes…"),
    REGISTRO_CLIENTE("Registrar cliente", "Preparando formulario…"),
    NUEVO_PEDIDO("Nuevo pedido", "Cargando catálogo…"),
    PEDIDOS("Pedidos", "Generando resumen de pedidos…"),
    PRODUCTOS("Productos", "Cargando productos…"),

    REPARTIDORES("Repartidores", "Cargando repartidores…")
}