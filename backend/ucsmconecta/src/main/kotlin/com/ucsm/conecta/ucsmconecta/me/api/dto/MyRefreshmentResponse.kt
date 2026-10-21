package com.ucsm.conecta.ucsmconecta.me.api.dto

import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import java.time.Instant
import java.util.UUID

data class MyRefreshmentResponse(

    val code: UUID,

    val status: RefreshmentStatus,

    val deliveredAt: Instant,

    val cancelledAt: Instant?
)