package com.ucsm.conecta.ucsmconecta.shared.exception

class ConflictException(
    val errorCode: String,
    override val message: String
) : RuntimeException(message)