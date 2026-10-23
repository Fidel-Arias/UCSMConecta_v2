package com.ucsm.conecta.ucsmconecta.presentationregistration.application.event

import com.ucsm.conecta.ucsmconecta.presentationregistration.api.websocket.PresentationRegistrationSocketEvent
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener
import java.time.Instant

@Component
class PresentationRegistrationWebSocketListener(
    private val messagingTemplate: SimpMessagingTemplate
) {
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun handle(event: PresentationRegistrationChangedEvent) {
        val destination = "/topic/congresses/${event.congressCode}/registrations"
        val message = PresentationRegistrationSocketEvent(
            type = event.type,
            congressCode = event.congressCode,
            sessionCode = event.sessionCode,
            registeredCount = event.registeredCount,
            capacity = event.capacity,
            registrationCode = event.registrationCode,
            attendanceCode = event.attendanceCode,
            attendedAt = event.attendedAt,
            occurredAt = Instant.now()
        )
        messagingTemplate.convertAndSend(destination, message)
    }
}
