package com.ucsm.conecta.ucsmconecta.me.api

import com.ucsm.conecta.ucsmconecta.me.api.dto.CreateMyVoteRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.MyVoteResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.UpdateMyVoteRequest
import com.ucsm.conecta.ucsmconecta.me.application.MeVoteService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/me/congresses/{congressCode}/votes"
)
class MeVoteController(

    private val service:
    MeVoteService
) {

    @GetMapping
    fun findAll(
        @PathVariable
        congressCode: UUID,

        authentication: Authentication
    ): List<MyVoteResponse> {

        return service.findAll(
            congressCode,
            authentication
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreateMyVoteRequest,

        authentication: Authentication
    ): MyVoteResponse {

        return service.create(
            congressCode,
            request,
            authentication
        )
    }

    @PatchMapping("/{voteCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        voteCode: UUID,

        @Valid
        @RequestBody
        request: UpdateMyVoteRequest,

        authentication: Authentication
    ): MyVoteResponse {

        return service.update(
            congressCode,
            voteCode,
            request,
            authentication
        )
    }
}