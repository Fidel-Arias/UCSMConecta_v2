package com.ucsm.conecta.ucsmconecta.me.api

import com.ucsm.conecta.ucsmconecta.me.api.dto.MyRefreshmentResponse
import com.ucsm.conecta.ucsmconecta.me.application.MeRefreshmentService
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/me/congresses/{congressCode}/refreshments"
)
class MeRefreshmentController(

    private val service:
    MeRefreshmentService
) {

    @GetMapping
    fun findAll(
        @PathVariable
        congressCode: UUID,

        authentication: Authentication
    ): List<MyRefreshmentResponse> {

        return service.findAll(
            congressCode,
            authentication
        )
    }
}