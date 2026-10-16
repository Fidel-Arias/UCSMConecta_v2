package com.ucsm.conecta.ucsmconecta.academic.professionalschool.api

import com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto.CreateProfessionalSchoolRequest
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto.ProfessionalSchoolResponse
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto.UpdateProfessionalSchoolRequest
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.application.ProfessionalSchoolService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/professional-schools"
)
@Validated
class ProfessionalSchoolController(
    private val professionalSchoolService:
    ProfessionalSchoolService
) {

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
        request:
        CreateProfessionalSchoolRequest,

        authentication: Authentication
    ): ProfessionalSchoolResponse {

        return professionalSchoolService
            .create(
                request,
                authentication
            )
    }

    @GetMapping
    fun search(
        @RequestParam(
            required = false
        )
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
    ): PageResponse<ProfessionalSchoolResponse> {

        return professionalSchoolService
            .search(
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
    ): ProfessionalSchoolResponse {

        return professionalSchoolService
            .findByCode(code)
    }

    @PreAuthorize(
        "hasRole('SUPER_ADMIN')"
    )
    @PatchMapping("/{code}")
    fun update(
        @PathVariable
        code: UUID,

        @Valid
        @RequestBody
        request:
        UpdateProfessionalSchoolRequest,

        authentication: Authentication
    ): ProfessionalSchoolResponse {

        return professionalSchoolService
            .update(
                code,
                request,
                authentication
            )
    }
}