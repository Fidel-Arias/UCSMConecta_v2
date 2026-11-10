package com.ucsm.conecta.ucsmconecta.credentialmail.api

import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.CredentialMailItemResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.CredentialMailStatus
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.CredentialMailSummaryResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.MailProviderCheckResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.SendCredentialMailsRequest
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.SendCredentialMailsResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.application.CredentialMailService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v2/congresses/{congressCode}/credential-mails")
@Validated
class CredentialMailController(
    private val service: CredentialMailService
) {

    @PreAuthorize("@congressAuthorizationService.canManage(#congressCode, authentication)")
    @GetMapping("/summary")
    fun summary(@PathVariable congressCode: UUID): CredentialMailSummaryResponse =
        service.summary(congressCode)

    @PreAuthorize("@congressAuthorizationService.canManage(#congressCode, authentication)")
    @GetMapping
    fun list(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) status: CredentialMailStatus?,
        @RequestParam(required = false) @Size(max = 100) search: String?,
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "15") @Min(1) @Max(100) size: Int
    ): PageResponse<CredentialMailItemResponse> =
        service.list(congressCode, status, search, page, size)

    @PreAuthorize("@congressAuthorizationService.canManage(#congressCode, authentication)")
    @PostMapping("/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun send(
        @PathVariable congressCode: UUID,
        @RequestBody(required = false) request: SendCredentialMailsRequest?
    ): SendCredentialMailsResponse =
        service.send(congressCode, request ?: SendCredentialMailsRequest())

    @PreAuthorize("@congressAuthorizationService.canManage(#congressCode, authentication)")
    @PostMapping("/{registrationCode}/resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun resend(
        @PathVariable congressCode: UUID,
        @PathVariable registrationCode: UUID
    ): SendCredentialMailsResponse =
        service.send(congressCode, SendCredentialMailsRequest(registrationCodes = listOf(registrationCode)))

    @PreAuthorize("@congressAuthorizationService.canManage(#congressCode, authentication)")
    @PostMapping("/providers/{providerKey}/check")
    fun checkProvider(
        @PathVariable congressCode: UUID,
        @PathVariable providerKey: String
    ): MailProviderCheckResponse =
        service.checkProvider(congressCode, providerKey)
}
