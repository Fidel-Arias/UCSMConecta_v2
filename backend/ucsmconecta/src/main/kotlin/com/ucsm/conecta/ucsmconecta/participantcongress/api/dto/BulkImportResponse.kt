package com.ucsm.conecta.ucsmconecta.participantcongress.api.dto

data class BulkImportResponse(
    val congressCode: String,
    val totalRows: Int,
    val successCount: Int,
    val failureCount: Int,
    val importedParticipants: List<ImportedParticipantSummaryDto> = emptyList(),
    val errors: List<RowImportErrorDto> = emptyList()
)

data class ImportedParticipantSummaryDto(
    val rowNumber: Int,
    val participantCongressCode: String,
    val documentNumber: String,
    val fullName: String,
    val email: String?
)
