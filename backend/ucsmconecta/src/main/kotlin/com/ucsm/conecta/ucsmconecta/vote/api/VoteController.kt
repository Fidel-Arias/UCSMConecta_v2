package com.ucsm.conecta.ucsmconecta.vote.api

import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.vote.api.dto.CreateVoteRequest
import com.ucsm.conecta.ucsmconecta.vote.api.dto.UpdateVoteRequest
import com.ucsm.conecta.ucsmconecta.vote.api.dto.VoteResponse
import com.ucsm.conecta.ucsmconecta.vote.application.VoteService
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/congresses/{congressCode}/votes"
)
@Validated
class VoteController(

    private val voteService:
    VoteService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreateVoteRequest
    ): VoteResponse {

        return voteService.create(
            congressCode,
            request
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping
    fun search(
        @PathVariable
        congressCode: UUID,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<VoteResponse> {

        return voteService.search(
            congressCode =
                congressCode,

            page =
                page,

            size =
                size
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping("/{voteCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        voteCode: UUID
    ): VoteResponse {

        return voteService.findByCode(
            congressCode,
            voteCode
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PatchMapping("/{voteCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        voteCode: UUID,

        @Valid
        @RequestBody
        request: UpdateVoteRequest
    ): VoteResponse {

        return voteService.update(
            congressCode,
            voteCode,
            request
        )
    }
}