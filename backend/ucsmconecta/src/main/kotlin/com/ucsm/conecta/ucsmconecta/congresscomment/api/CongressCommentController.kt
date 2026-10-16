package com.ucsm.conecta.ucsmconecta.congresscomment.api

import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CongressCommentResponse
import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CreateCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.UpdateCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.congresscomment.application.CongressCommentService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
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
    "/api/v2/congresses/{congressCode}/comments"
)
@Validated
class CongressCommentController(

    private val commentService:
    CongressCommentService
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
        request: CreateCongressCommentRequest
    ): CongressCommentResponse {

        return commentService.create(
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

        @RequestParam(required = false)
        active: Boolean?,

        @RequestParam(defaultValue = "true")
        rootOnly: Boolean,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<CongressCommentResponse> {

        return commentService.search(
            congressCode =
                congressCode,

            active =
                active,

            rootOnly =
                rootOnly,

            page =
                page,

            size =
                size
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping("/{commentCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        commentCode: UUID
    ): CongressCommentResponse {

        return commentService.findByCode(
            congressCode,
            commentCode
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PatchMapping("/{commentCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        commentCode: UUID,

        @Valid
        @RequestBody
        request: UpdateCongressCommentRequest
    ): CongressCommentResponse {

        return commentService.update(
            congressCode,
            commentCode,
            request
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @DeleteMapping("/{commentCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        commentCode: UUID
    ) {

        commentService.delete(
            congressCode,
            commentCode
        )
    }
}