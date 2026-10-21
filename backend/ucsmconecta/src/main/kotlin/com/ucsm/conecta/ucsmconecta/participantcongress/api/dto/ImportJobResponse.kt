package com.ucsm.conecta.ucsmconecta.participantcongress.api.dto

import java.time.Instant

enum class ImportJobStatus {
    PROCESSING,
    COMPLETED,
    FAILED
}

data class ImportJobResponse(
    val jobId: String,
    val congressCode: String,
    val status: ImportJobStatus,
    val totalRows: Int = 0,
    val processedRows: Int = 0,
    val successCount: Int = 0,
    val failureCount: Int = 0,
    val message: String? = null,
    val importedParticipants: List<ImportedParticipantSummaryDto> = emptyList(),
    val errors: List<RowImportErrorDto> = emptyList(),
    val startedAt: Instant = Instant.now(),
    val completedAt: Instant? = null
)
