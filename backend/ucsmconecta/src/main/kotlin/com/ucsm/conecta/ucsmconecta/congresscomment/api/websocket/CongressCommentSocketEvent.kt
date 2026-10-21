package com.ucsm.conecta.ucsmconecta.congresscomment.api.websocket

import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CongressCommentResponse
import com.ucsm.conecta.ucsmconecta.congresscomment.application.event.CongressCommentEventType
import java.time.Instant
import java.util.UUID

data class CongressCommentSocketEvent(

    val type:
    CongressCommentEventType,

    val congressCode:
    UUID,

    val comment:
    CongressCommentResponse,

    val occurredAt:
    Instant
)