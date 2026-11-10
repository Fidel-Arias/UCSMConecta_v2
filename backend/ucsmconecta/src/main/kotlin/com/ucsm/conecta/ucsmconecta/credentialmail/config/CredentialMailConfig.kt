package com.ucsm.conecta.ucsmconecta.credentialmail.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.Executor

@Configuration
@EnableConfigurationProperties(MailProperties::class)
class CredentialMailConfig {

    /** Un solo hilo: los correos salen de uno en uno y respetan la pausa entre envíos. */
    @Bean(name = ["mailTaskExecutor"])
    fun mailTaskExecutor(): Executor {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = 1
        executor.maxPoolSize = 1
        executor.queueCapacity = 20
        executor.setThreadNamePrefix("CredentialMail-")
        executor.initialize()
        return executor
    }
}
