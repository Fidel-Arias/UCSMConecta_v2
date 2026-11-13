package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence.CongressCommentJpaEntity
import com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence.CongressCommentJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyCollection
import org.mockito.ArgumentMatchers.anyBoolean
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import org.springframework.security.core.Authentication
import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class MeCongressCommentServiceTest {

    private val congressCode = UUID.randomUUID()
    private val resolver = mock(CurrentParticipantResolver::class.java)
    private val commentRepository = mock(CongressCommentJpaRepository::class.java)
    private val participantCongressRepository = mock(ParticipantCongressJpaRepository::class.java)
    private val service = MeCongressCommentService(resolver, commentRepository, participantCongressRepository, mock(), mock(ApplicationEventPublisher::class.java))
    private val auth = mock(Authentication::class.java)

    // Mockito devuelve null en sus matchers y Kotlin no lo admite en parámetros no nulos: estos envoltorios lo resuelven
    private fun <T> eqK(value: T): T { eq(value); return value }
    private fun anyBool(): Boolean { anyBoolean(); return false }
    private fun anyPageable(): Pageable { any(Pageable::class.java); return Pageable.unpaged() }
    private fun anyCodes(): Collection<UUID> { anyCollection<UUID>(); return emptyList() }
    private fun anyUuid(): UUID { any(UUID::class.java); return UUID(0, 0) }

    private fun comment(parent: CongressCommentJpaEntity? = null): CongressCommentJpaEntity {
        val c = mock(CongressCommentJpaEntity::class.java)
        `when`(c.code).thenReturn(UUID.randomUUID())
        `when`(c.content).thenReturn("texto")
        `when`(c.isActive).thenReturn(true)
        `when`(c.createdAt).thenReturn(Instant.parse("2026-11-12T15:00:00Z"))
        `when`(c.parentComment).thenReturn(parent)
        val pc = mock(ParticipantCongressJpaEntity::class.java, org.mockito.Mockito.RETURNS_DEEP_STUBS)
        `when`(pc.code).thenReturn(UUID.randomUUID())
        `when`(pc.participant.code).thenReturn(UUID.randomUUID())
        `when`(pc.participant.person.code).thenReturn(UUID.randomUUID())
        `when`(pc.participant.person.names).thenReturn("Ana")
        `when`(pc.participant.person.paternalSurname).thenReturn("Lopez")
        `when`(pc.participant.person.maternalSurname).thenReturn(null)
        `when`(c.participantCongress).thenReturn(pc)
        return c
    }

    private fun givenMember() {
        val participant = mock(ParticipantJpaEntity::class.java)
        `when`(participant.id).thenReturn(7L)
        `when`(resolver.resolve(auth)).thenReturn(participant)
        `when`(participantCongressRepository.findByParticipantIdAndCongressCodeWithDetails(7L, congressCode))
            .thenReturn(mock(ParticipantCongressJpaEntity::class.java))
    }

    @Test
    fun `las respuestas de toda la pagina se piden en una sola consulta y cada una va con su comentario`() {
        givenMember()
        val root1 = comment(); val root2 = comment(); val root3 = comment()
        val reply1 = comment(root1); val reply2 = comment(root1); val reply3 = comment(root2)
        `when`(commentRepository.findByCongress(eqK(congressCode), eqK(true), anyBool(), anyPageable()))
            .thenReturn(PageImpl(listOf(root1, root2, root3)))
        `when`(commentRepository.findActiveRepliesByParentCodes(anyCodes(), eqK(congressCode)))
            .thenReturn(listOf(reply1, reply2, reply3))

        val page = service.search(congressCode, rootOnly = true, page = 0, size = 20, authentication = auth)

        assertEquals(listOf(2, 1, 0), page.content.map { it.replies.size })
        assertEquals(listOf(reply1.code, reply2.code), page.content[0].replies.map { it.code })
        assertEquals(root1.code, page.content[0].replies[0].parentCommentCode)
        // una sola consulta de respuestas para toda la pagina, y nunca una por comentario
        verify(commentRepository, times(1)).findActiveRepliesByParentCodes(anyCodes(), eqK(congressCode))
        verify(commentRepository, never()).findActiveReplies(anyUuid(), anyUuid())
    }

    @Test
    fun `con rootOnly false no se piden respuestas`() {
        givenMember()
        val comments = listOf(comment(), comment())
        `when`(commentRepository.findByCongress(eqK(congressCode), eqK(true), anyBool(), anyPageable()))
            .thenReturn(PageImpl(comments))

        val page = service.search(congressCode, rootOnly = false, page = 0, size = 20, authentication = auth)

        assertEquals(listOf(0, 0), page.content.map { it.replies.size })
        verify(commentRepository, never()).findActiveRepliesByParentCodes(anyCodes(), anyUuid())
    }
}
