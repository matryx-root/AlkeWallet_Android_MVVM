package com.example.interfazandroid.ui.state

data class OperationState(
    val loading: Boolean = false,
    val message: String? = null,
    val completed: Boolean = false
)

fun String?.orDefaultError(): String = this ?: "No se pudo completar la accion"
