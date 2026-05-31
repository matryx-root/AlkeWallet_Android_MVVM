package com.example.interfazandroid

import java.io.IOException

class ServerUnavailableException(
    message: String = "Servidor local no disponible. Inicia la API y revisa la conexion USB/emulador."
) : IOException(message)

class AuthenticationRequiredException(
    message: String = "Sesion no disponible. Inicia sesion nuevamente."
) : IllegalStateException(message)
