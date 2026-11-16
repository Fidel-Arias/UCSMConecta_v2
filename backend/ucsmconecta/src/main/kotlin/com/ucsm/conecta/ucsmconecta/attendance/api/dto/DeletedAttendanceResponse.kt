package com.ucsm.conecta.ucsmconecta.attendance.api.dto

import java.util.UUID

data class DeletedAttendanceResponse(
    val code: UUID,
    /** Si la asistencia tenía un voto, se eliminó junto con ella. */
    val deletedVote: Boolean,
    /** Identificador del registro de auditoría. */
    val auditId: Long?
)
