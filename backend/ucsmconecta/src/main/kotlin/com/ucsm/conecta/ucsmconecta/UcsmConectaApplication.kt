package com.ucsm.conecta.ucsmconecta

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

@SpringBootApplication
class UcsmConectaApplication

fun main(args: Array<String>) {
	runApplication<UcsmConectaApplication>(*args)
}
