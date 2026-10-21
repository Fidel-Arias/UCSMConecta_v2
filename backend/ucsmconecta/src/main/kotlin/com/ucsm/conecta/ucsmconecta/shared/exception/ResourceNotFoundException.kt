package com.ucsm.conecta.ucsmconecta.shared.exception

class ResourceNotFoundException(
    val errorCode: String,
    override val message: String
) : RuntimeException(message)