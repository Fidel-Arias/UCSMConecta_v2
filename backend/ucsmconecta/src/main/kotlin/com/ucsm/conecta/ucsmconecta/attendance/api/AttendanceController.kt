package com.ucsm.conecta.ucsmconecta.attendance.api

import com.ucsm.conecta.ucsmconecta.attendance.api.dto.AttendanceResponse
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.CancelAttendanceRequest
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.CreateAttendanceRequest
import com.ucsm.conecta.ucsmconecta.attendance.application.AttendanceService
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.Valid
import jakarta.servlet.http.HttpServletRequest
import com.ucsm.conecta.ucsmconecta.shared.util.ClientIpResolver
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.DeletedAttendanceResponse
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.DeleteAttendanceRequest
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
    "/api/v2/congresses/{congressCode}/attendances"
)
@Validated
class AttendanceController(

    private val attendanceService:
    AttendanceService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManageAttendance(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(
        HttpStatus.CREATED
    )
    fun register(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreateAttendanceRequest,

        authentication: Authentication
    ): AttendanceResponse {

        return attendanceService.register(
            congressCode =
                congressCode,

            request =
                request,

            authentication =
                authentication
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManageAttendance(#congressCode, authentication)"
    )
    @GetMapping
    fun search(
        @PathVariable
        congressCode: UUID,

        @RequestParam(required = false)
        status: AttendanceStatus?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int,

        /** DNI (empieza por) o parte del nombre. */
        @RequestParam(required = false)
        q: String?,

        /** Solo las asistencias de ese día (AAAA-MM-DD). */
        @RequestParam(required = false)
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
        date: java.time.LocalDate?
    ): PageResponse<AttendanceResponse> {

        return attendanceService.search(
            congressCode =
                congressCode,

            status =
                status,

            page =
                page,

            size =
                size,

            q =
                q,

            date =
                date
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManageAttendance(#congressCode, authentication)"
    )
    @GetMapping("/{attendanceCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        attendanceCode: UUID
    ): AttendanceResponse {

        return attendanceService
            .findByCode(
                congressCode =
                    congressCode,

                attendanceCode =
                    attendanceCode
            )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManageAttendance(#congressCode, authentication)"
    )
    @PostMapping("/{attendanceCode}/cancel")
    fun cancel(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        attendanceCode: UUID,

        @Valid
        @RequestBody
        request: CancelAttendanceRequest,

        authentication: Authentication
    ): AttendanceResponse {

        return attendanceService.cancel(
            congressCode =
                congressCode,

            attendanceCode =
                attendanceCode,

            request =
                request,

            authentication =
                authentication
        )
    }

    /**
     * Elimina definitivamente una asistencia. Solo SUPER_ADMIN y ADMIN (del congreso): el personal de asistencia y los
     * organizadores pueden cancelar, pero no borrar. Queda registrado quién, desde qué IP pública y por qué.
     */
    @PreAuthorize(
        "hasAnyRole('SUPER_ADMIN','ADMIN') and @congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @DeleteMapping("/{attendanceCode}")
    fun delete(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        attendanceCode: UUID,

        @Valid
        @RequestBody
        request: DeleteAttendanceRequest,

        authentication: Authentication,

        httpRequest: HttpServletRequest
    ): DeletedAttendanceResponse {

        return attendanceService.delete(
            congressCode = congressCode,
            attendanceCode = attendanceCode,
            request = request,
            authentication = authentication,
            client = ClientIpResolver.resolve(httpRequest)
        )
    }
}
