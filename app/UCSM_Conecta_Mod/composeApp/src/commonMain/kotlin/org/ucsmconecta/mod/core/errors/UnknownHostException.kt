package org.ucsmconecta.mod.core.errors

expect class ConnectionError(message: String) : Exception

class UnauthorizedException(message: String = "Token expirado o no autorizado"): Exception(message)