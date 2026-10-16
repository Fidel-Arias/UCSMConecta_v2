package com.ucsm.conecta.ucsmconecta.congresscomment.application.event

import com.ucsm.conecta.ucsmconecta.congresscomment.api.websocket.CongressCommentSocketEvent
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener
import java.time.Instant

@Component
class CongressCommentWebSocketListener(

    private val messagingTemplate:
    SimpMessagingTemplate
) {

    @TransactionalEventListener(
        phase = TransactionPhase.AFTER_COMMIT
    )
    fun handle(
        event: CongressCommentChangedEvent
    ) {

        val destination =
            "/topic/congresses/" +
                    event.congressCode +
                    "/comments"

        val message =
            CongressCommentSocketEvent(
                type =
                    event.type,

                congressCode =
                    event.congressCode,

                comment =
                    event.comment,

                occurredAt =
                    Instant.now()
            )

        messagingTemplate
            .convertAndSend(
                destination,
                message
            )
    }
}