package com.ucsm.conecta.ucsmconecta.me.api.dto

import java.time.Instant
import java.util.UUID

data class MyVoteResponse(

    val code: UUID,

    val score: Short,

    val createdAt: Instant,

    val updatedAt: Instant?,

    val attendance: AttendanceSummary
) {

    data class AttendanceSummary(
        val code: UUID,
        val presentationCode: UUID,
        val presentationTitle: String,
        val sessionCode: UUID
    )
}