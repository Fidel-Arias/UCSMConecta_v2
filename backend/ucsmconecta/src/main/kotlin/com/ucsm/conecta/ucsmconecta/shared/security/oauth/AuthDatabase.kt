package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.springframework.beans.factory.DisposableBean
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate

/**
 * Conexión propia, con un usuario de BD que solo ve el esquema auth (tokens OAuth), distinta de la del resto de la API.
 * Así una inyección SQL en la API (usuario appucsm) no puede leer los tokens.
 *
 * No se expone como DataSource ni JdbcTemplate: eso desactivaría la conexión principal de Spring Boot.
 * Si no se definen AUTH_DB_USERNAME / AUTH_DB_PASSWORD usa las credenciales principales (sigue funcionando, sin la separación).
 */
class AuthDatabase(url: String, username: String, password: String, poolSize: Int) : DisposableBean {

    private val pool = HikariDataSource(HikariConfig().also {
        it.poolName = "auth-pool"
        it.jdbcUrl = url
        it.username = username
        it.password = password
        it.maximumPoolSize = poolSize
        it.minimumIdle = 1
        it.connectionInitSql = "SET search_path TO auth" // Spring nombra la tabla sin esquema
    })

    val jdbc = JdbcTemplate(pool)

    override fun destroy() = pool.close()
}

@Configuration
class AuthDatabaseConfig {

    @Bean
    fun authDatabase(
        @Value("\${spring.datasource.url}") url: String,
        @Value("\${app.auth-db.username:\${spring.datasource.username}}") username: String,
        @Value("\${app.auth-db.password:\${spring.datasource.password}}") password: String,
        @Value("\${app.auth-db.pool-size:10}") poolSize: Int
    ): AuthDatabase = AuthDatabase(url, username, password, poolSize)
}
