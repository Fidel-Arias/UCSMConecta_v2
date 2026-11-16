package com.ucsm.conecta.ucsmconecta.attendance.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/** Eliminar una asistencia es irreversible: el motivo es obligatorio y queda en la auditoría. */
data class DeleteAttendanceRequest(
    @field:NotBlank(message = "El motivo es obligatorio")
    @field:Size(min = 5, max = 500, message = "El motivo debe tener entre 5 y 500 caracteres")
    val reason: String
)
