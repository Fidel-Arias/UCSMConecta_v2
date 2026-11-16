package com.ucsm.conecta.ucsmconecta.shared.security

import com.ucsm.conecta.ucsmconecta.shared.security.handler.RestAccessDeniedHandler
import com.ucsm.conecta.ucsmconecta.shared.security.login.LoginIdentifierFilter
import com.ucsm.conecta.ucsmconecta.shared.security.handler.RestAuthenticationEntryPoint
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.core.convert.converter.Converter
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.authentication.AuthenticationProvider
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.web.PortMapper
import org.springframework.security.web.PortMapperImpl
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher
import org.springframework.web.cors.CorsConfigurationSource

@Configuration
@EnableMethodSecurity
class SecurityConfig(

    private val authenticationProvider:
    AuthenticationProvider,

    private val jwtAuthenticationConverter:
    Converter<Jwt, AbstractAuthenticationToken>,

    private val restAuthenticationEntryPoint:
    RestAuthenticationEntryPoint,

    private val restAccessDeniedHandler:
    RestAccessDeniedHandler,

    private val corsConfigurationSource:
    CorsConfigurationSource,

    private val loginSuccessHandler:
    com.ucsm.conecta.ucsmconecta.shared.security.login.LoginSuccessHandler,

    private val loginFailureHandler:
    com.ucsm.conecta.ucsmconecta.shared.security.login.LoginFailureHandler

) {

    @Bean
    fun portMapper(): PortMapper {
        val portMapper = PortMapperImpl()
        portMapper.setPortMappings(
            mapOf(
                "8080" to "443",
                "7550" to "443",
                "80" to "443",
                "443" to "443"
            )
        )
        return portMapper
    }

    @Bean
    @Order(2)
    fun applicationSecurityFilterChain(
        http: HttpSecurity
    ): SecurityFilterChain {

        val csrfRepository =
            CookieCsrfTokenRepository
                .withHttpOnlyFalse()

        csrfRepository.setCookieName(
            "XSRF-TOKEN"
        )

        csrfRepository.setHeaderName(
            "X-XSRF-TOKEN"
        )

        csrfRepository.setParameterName(
            "_csrf"
        )

        http

            .authenticationProvider(
                authenticationProvider
            )

            .portMapper {
                it.portMapper(portMapper())
            }

            .csrf { csrf ->
                csrf.csrfTokenRepository(
                    csrfRepository
                )
                csrf.ignoringRequestMatchers(
                    "/api/**"
                )
            }

            .cors {
                it.configurationSource(corsConfigurationSource)
            }

            .authorizeHttpRequests {

                /*
                 * Formulario de login personalizado y recursos estáticos
                 */
                it.requestMatchers(
                    "/login",
                    "/login/**",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/fonts/**",
                    "/favicon.ico"
                ).permitAll()

                /*
                 * Descargas públicas (APK de la app para los participantes).
                 */
                it.requestMatchers(
                    "/api/v2/public/**"
                ).permitAll()

                /*
                 * Endpoint para obtener CSRF.
                 */
                it.requestMatchers(
                    "/api/v2/auth/csrf",
                    "/api/v2/auth/change-password"
                ).permitAll()

                /*
                 * Errores internos de Spring.
                 */
                it.requestMatchers(
                    "/error"
                ).permitAll()

                /*
                 * Se permite el hanshake a usuarios autenticados
                 */
                it.requestMatchers(
                    "/ws/**"
                ).authenticated()

                /*
                 * Funciones del personal: se exige un rol de personal ANTES de leer el cuerpo de la petición.
                 * (@PreAuthorize en cada método sigue afinando qué rol puede hacer qué.) Sin esta regla, un participante
                 * con un cuerpo inválido recibía 400 en vez de 403.
                 */
                it.requestMatchers(
                    "/api/colaborador/**"
                ).hasAnyRole(
                    "SUPER_ADMIN",
                    "ADMIN",
                    "ORGANIZER",
                    "ATTENDANCE_STAFF",
                    "REFRESHMENT_STAFF"
                )

                /*
                 * Todo lo demás requiere autenticación.
                 */
                it.anyRequest()
                    .authenticated()
            }

            /*
             * Redirección a la vista HTML de Login personalizada de UCSM Conecta.
             * IMPORTANTE: alwaysUse = false permite respetar las peticiones OAuth2 guardadas (SavedRequest)
             * de las aplicaciones móviles (UCSM_Conecta y UCSM_Conecta_Mod).
             */
            .formLogin { form ->
                form
                    .loginPage("/login")
                    .loginProcessingUrl("/login")
                    .successHandler(loginSuccessHandler)
                    .failureHandler(loginFailureHandler)
                    .permitAll()
            }

            /*
             * Valida y normaliza el usuario (correo o DNI) antes de autenticar.
             */
            .addFilterBefore(LoginIdentifierFilter(), UsernamePasswordAuthenticationFilter::class.java)

            /*
             * Bearer JWT para Mobile/API.
             */
            .oauth2ResourceServer { resourceServer ->

                resourceServer.jwt { jwt ->

                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter
                    )
                }
            }

        .exceptionHandling { exceptions ->

            exceptions
                .defaultAuthenticationEntryPointFor(
                restAuthenticationEntryPoint,
                PathPatternRequestMatcher.withDefaults()
                    .matcher("/api/**")
            )

            exceptions
                .accessDeniedHandler(
                    restAccessDeniedHandler
                )
        }

        .logout {

            it.logoutUrl(
                "/api/v2/auth/logout"
            )

            it.invalidateHttpSession(
                true
            )

            it.clearAuthentication(
                true
            )

            it.deleteCookies(
                "UCSM_SESSION",
                "JSESSIONID"
            )

            it.logoutSuccessHandler { _, response, _ ->
                response.status = 200
                response.contentType = "application/json;charset=UTF-8"
                response.writer.write("""{"message": "Sesión cerrada correctamente"}""")
            }
        }

        return http.build()
    }
}