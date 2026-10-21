package com.ucsm.conecta.ucsmconecta.shared.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.ZoneId

@Configuration
class TimeConfig {

    @Bean
    fun applicationZoneId(): ZoneId =
        ZoneId.of("America/Lima")

    @Bean
    fun clock(): Clock =
        Clock.systemUTC()
}