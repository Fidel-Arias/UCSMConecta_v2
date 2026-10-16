package com.ucsm.conecta.ucsmconecta.identity.person.api

import com.ucsm.conecta.ucsmconecta.identity.person.api.dto.CreatePersonRequest
import com.ucsm.conecta.ucsmconecta.identity.person.api.dto.PersonResponse
import com.ucsm.conecta.ucsmconecta.identity.person.api.dto.UpdatePersonRequest
import com.ucsm.conecta.ucsmconecta.identity.person.application.PersonService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/persons"
)
@Validated
@PreAuthorize(
    "hasRole('SUPER_ADMIN')"
)
class PersonController(

    private val personService:
    PersonService
) {

    @PostMapping
    @ResponseStatus(
        HttpStatus.CREATED
    )
    fun create(
        @Valid
        @RequestBody
        request: CreatePersonRequest,

        authentication: Authentication
    ): PersonResponse {

        return personService.create(
            request,
            authentication
        )
    }

    @GetMapping
    fun search(
        @RequestParam(
            required = false
        )
        @Size(max = 100)
        search: String?,

        @RequestParam(
            required = false
        )
        active: Boolean?,

        @RequestParam(
            defaultValue = "0"
        )
        @Min(0)
        page: Int,

        @RequestParam(
            defaultValue = "20"
        )
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<PersonResponse> {

        return personService.search(
            search =
                search,

            active =
                active,

            page =
                page,

            size =
                size
        )
    }

    @GetMapping("/{code}")
    fun findByCode(
        @PathVariable
        code: UUID
    ): PersonResponse {

        return personService
            .findByCode(code)
    }

    @GetMapping(
        "/by-document/{documentNumber}"
    )
    fun findByDocumentNumber(
        @PathVariable
        documentNumber: String
    ): PersonResponse {

        return personService
            .findByDocumentNumber(
                documentNumber
            )
    }

    @PatchMapping("/{code}")
    fun update(
        @PathVariable
        code: UUID,

        @Valid
        @RequestBody
        request: UpdatePersonRequest,

        authentication: Authentication
    ): PersonResponse {

        return personService.update(
            code,
            request,
            authentication
        )
    }
}