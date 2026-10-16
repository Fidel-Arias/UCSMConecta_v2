package com.ucsm.conecta.ucsmconecta.congress.api

import com.ucsm.conecta.ucsmconecta.congress.api.dto.CreateCongressRequest
import com.ucsm.conecta.ucsmconecta.congress.api.dto.CongressResponse
import com.ucsm.conecta.ucsmconecta.congress.api.dto.UpdateCongressRequest
import com.ucsm.conecta.ucsmconecta.congress.application.CongressService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v2/congresses")
class CongressController(
    private val congressService:
    CongressService
) {

    /*
     * Crear un congreso es una operación global.
     */
    @PreAuthorize(
        "hasRole('SUPER_ADMIN')"
    )
    @PostMapping
    @ResponseStatus(
        HttpStatus.CREATED
    )
    fun create(
        @Valid
        @RequestBody
        request: CreateCongressRequest,

        authentication: Authentication
    ): CongressResponse {

        return congressService.create(
            request,
            authentication
        )
    }

    /*
     * De momento la lista completa es únicamente
     * para SUPER_ADMIN.
     *
     * Después agregaremos "mis congresos".
     */
    @PreAuthorize(
        "isAuthenticated()"
    )
    @GetMapping
    fun findAll():
            List<CongressResponse> {

        return congressService
            .findAll()
    }

    /*
     * SUPER_ADMIN o usuario con capacidad de gestión
     * sobre ESTE congreso.
     */
    @PreAuthorize(
        """
        @congressAuthorizationService
            .canManage(#code, authentication)
        """
    )
    @GetMapping("/{code}")
    fun findByCode(
        @PathVariable
        code: UUID
    ): CongressResponse {

        return congressService
            .findByCode(code)
    }

    @PreAuthorize(
        """
        @congressAuthorizationService
            .canManage(#code, authentication)
        """
    )
    @PatchMapping("/{code}")
    fun update(
        @PathVariable
        code: UUID,

        @Valid
        @RequestBody
        request: UpdateCongressRequest,

        authentication: Authentication
    ): CongressResponse {

        return congressService.update(
            code,
            request,
            authentication
        )
    }
}