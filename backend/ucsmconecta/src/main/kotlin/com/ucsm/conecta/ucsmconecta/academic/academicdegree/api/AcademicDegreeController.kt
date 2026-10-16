package com.ucsm.conecta.ucsmconecta.academic.academicdegree.api

import com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto.AcademicDegreeResponse
import com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto.CreateAcademicDegreeRequest
import com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto.UpdateAcademicDegreeRequest
import com.ucsm.conecta.ucsmconecta.academic.academicdegree.application.AcademicDegreeService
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
    "/api/v2/academic-degrees"
)
@Validated
class AcademicDegreeController(

    private val academicDegreeService:
    AcademicDegreeService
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
        CreateAcademicDegreeRequest,

        authentication:
        Authentication
    ): AcademicDegreeResponse {

        return academicDegreeService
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
    ): PageResponse<AcademicDegreeResponse> {

        return academicDegreeService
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
    ): AcademicDegreeResponse {

        return academicDegreeService
            .findByCode(
                code
            )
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
        UpdateAcademicDegreeRequest,

        authentication:
        Authentication
    ): AcademicDegreeResponse {

        return academicDegreeService
            .update(
                code,
                request,
                authentication
            )
    }
}