package com.ucsm.conecta.ucsmconecta.shared.exception

class BusinessRuleException(
    val errorCode: String,
    override val message: String
) : RuntimeException(message)