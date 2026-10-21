package org.ucsmconecta.core.errors

open class BackendException(message: String, cause: Throwable? = null) : Exception(message, cause)

class ConnectionError(message: String) : BackendException(message)

class UnauthorizedException(message: String) : BackendException(message)

class EntityNotFound(message: String) : BackendException(message)

class BusinessRuleViolationException(message: String) : BackendException(message)
