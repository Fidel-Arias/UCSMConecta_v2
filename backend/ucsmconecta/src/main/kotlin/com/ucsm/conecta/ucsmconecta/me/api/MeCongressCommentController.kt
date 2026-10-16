package com.ucsm.conecta.ucsmconecta.me.api

import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CongressCommentResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.CreateMyCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.UpdateMyCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.me.application.MeCongressCommentService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/me/congresses/{congressCode}/comments"
)
@Validated
class MeCongressCommentController(

    private val commentService:
    MeCongressCommentService
) {

    @GetMapping
    fun search(
        @PathVariable
        congressCode: UUID,

        @RequestParam(defaultValue = "true")
        rootOnly: Boolean,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int,

        authentication: Authentication
    ): PageResponse<CongressCommentResponse> {

        return commentService.search(
            congressCode = congressCode,
            rootOnly = rootOnly,
            page = page,
            size = size,
            authentication = authentication
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreateMyCongressCommentRequest,

        authentication: Authentication
    ): CongressCommentResponse {

        return commentService.create(
            congressCode = congressCode,
            request = request,
            authentication = authentication
        )
    }

    @PatchMapping("/{commentCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        commentCode: UUID,

        @Valid
        @RequestBody
        request: UpdateMyCongressCommentRequest,

        authentication: Authentication
    ): CongressCommentResponse {

        return commentService.update(
            congressCode = congressCode,
            commentCode = commentCode,
            request = request,
            authentication = authentication
        )
    }

    @DeleteMapping("/{commentCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        commentCode: UUID,

        authentication: Authentication
    ) {

        commentService.delete(
            congressCode = congressCode,
            commentCode = commentCode,
            authentication = authentication
        )
    }
}
