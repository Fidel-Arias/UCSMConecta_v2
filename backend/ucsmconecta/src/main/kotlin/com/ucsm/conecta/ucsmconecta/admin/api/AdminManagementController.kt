package com.ucsm.conecta.ucsmconecta.admin.api

import com.ucsm.conecta.ucsmconecta.admin.api.dto.AdminUserResponse
import com.ucsm.conecta.ucsmconecta.admin.api.dto.CreateAdminRequest
import com.ucsm.conecta.ucsmconecta.admin.api.dto.UpdateAdminRequest
import com.ucsm.conecta.ucsmconecta.admin.application.AdminManagementService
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
@RequestMapping("/api/v2/admins")
@Validated
@PreAuthorize("hasRole('SUPER_ADMIN')")
class AdminManagementController(
    private val adminManagementService: AdminManagementService
) {

    @GetMapping
    fun search(
        @RequestParam(required = false) @Size(max = 100) search: String?,
        @RequestParam(required = false) active: Boolean?,
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PageResponse<AdminUserResponse> {
        return adminManagementService.searchAdmins(
            search = search,
            active = active,
            page = page,
            size = size
        )
    }

    @GetMapping("/{code}")
    fun getByCode(
        @PathVariable code: UUID
    ): AdminUserResponse {
        return adminManagementService.getAdminByCode(code)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @Valid @RequestBody request: CreateAdminRequest,
        authentication: Authentication
    ): AdminUserResponse {
        return adminManagementService.createAdmin(request, authentication)
    }

    @PatchMapping("/{code}")
    fun update(
        @PathVariable code: UUID,
        @RequestBody request: UpdateAdminRequest,
        authentication: Authentication
    ): AdminUserResponse {
        return adminManagementService.updateAdmin(code, request, authentication)
    }
}
