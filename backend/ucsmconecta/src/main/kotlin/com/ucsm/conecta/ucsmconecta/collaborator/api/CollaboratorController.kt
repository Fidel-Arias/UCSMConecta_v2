package com.ucsm.conecta.ucsmconecta.collaborator.api

import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataRequestAsistencia
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataRequestParticipante
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataRequestRefrigerio
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseCollaborator
import com.ucsm.conecta.ucsmconecta.collaborator.application.CollaboratorService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/colaborador")
class CollaboratorController(
    private val collaboratorService: CollaboratorService
) {

    @PostMapping("/registrar-participante")
    fun registrarParticipante(
        @RequestBody request: DataRequestParticipante,
        @RequestParam(required = false) escuelaCod: String?,
        @RequestParam(required = false) congresoCod: String?
    ): DataResponseCollaborator {
        return try {
            collaboratorService.registrarParticipante(request, escuelaCod, congresoCod)
        } catch (e: Exception) {
            DataResponseCollaborator(error = e.message ?: "Error al registrar participante en el servidor.")
        }
    }

    @PostMapping("/registrar-asistencia")
    fun registrarAsistencia(
        @RequestBody request: DataRequestAsistencia
    ): DataResponseCollaborator {
        return try {
            collaboratorService.registrarAsistencia(request)
        } catch (e: Exception) {
            DataResponseCollaborator(error = e.message ?: "Error al registrar asistencia en el servidor.")
        }
    }

    @PostMapping("/registrar-refrigerio")
    fun registrarRefrigerio(
        @RequestBody request: DataRequestRefrigerio
    ): DataResponseCollaborator {
        return try {
            collaboratorService.registrarRefrigerio(request)
        } catch (e: Exception) {
            DataResponseCollaborator(error = e.message ?: "Error al registrar refrigerio en el servidor.")
        }
    }

    @GetMapping("/asistencias-bloque/{bloqueId}")
    fun getAsistenciasPorBloque(
        @PathVariable bloqueId: Long,
        @RequestParam(required = false) ubicacionId: Long?,
        @RequestParam(required = false) ubicacionCod: String?
    ): List<com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseAsistenciaRegistrada> {
        return collaboratorService.obtenerAsistenciasPorBloque(bloqueId, ubicacionId, ubicacionCod)
    }

    @GetMapping("/aforo/{bloqueId}")
    fun getAforoPorBloque(
        @PathVariable bloqueId: Long,
        @RequestParam(required = false) ubicacionId: Long?,
        @RequestParam(required = false) ubicacionCod: String?
    ): com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseAforo {
        return collaboratorService.obtenerAforoYAsistenciasPorBloque(bloqueId, ubicacionId, ubicacionCod)
    }
}


