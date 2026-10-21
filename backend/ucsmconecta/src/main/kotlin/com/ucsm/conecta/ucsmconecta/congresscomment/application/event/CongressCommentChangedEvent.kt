package com.ucsm.conecta.ucsmconecta.congresscomment.application.event

import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CongressCommentResponse
import java.util.UUID

data class CongressCommentChangedEvent(

    val type:
    CongressCommentEventType,

    val congressCode:
    UUID,

    val comment:
    CongressCommentResponse
)

enum class CongressCommentEventType {

    CREATED,

    UPDATED,

    DELETED
}