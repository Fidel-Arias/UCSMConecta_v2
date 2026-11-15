package org.ucsmconecta.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.data.model.me.MeCongressDto
import org.ucsmconecta.data.model.me.MeProfileDto
import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.data.model.me.MyRefreshmentDto
import org.ucsmconecta.data.model.me.VoteDto
import org.ucsmconecta.domain.usecase.CancelRegistrationUseCase
import org.ucsmconecta.domain.usecase.DeleteCommentUseCase
import org.ucsmconecta.domain.usecase.GetAttendancesUseCase
import org.ucsmconecta.domain.usecase.GetCongressScheduleUseCase
import org.ucsmconecta.domain.usecase.GetCongressesUseCase
import org.ucsmconecta.domain.usecase.GetLiveCommentsUseCase
import org.ucsmconecta.domain.usecase.GetRefreshmentsUseCase
import org.ucsmconecta.domain.usecase.GetStudentProfileUseCase
import org.ucsmconecta.domain.usecase.PostLiveCommentUseCase
import org.ucsmconecta.domain.usecase.RegisterToPresentationUseCase
import org.ucsmconecta.domain.usecase.VotePresentationUseCase

import org.ucsmconecta.core.errors.UnauthorizedException
import org.ucsmconecta.core.security.getCredentialStore
import org.ucsmconecta.core.security.TokenStorage
import org.ucsmconecta.data.network.ApiService

// ── Estados sellados para feedback de acciones ────────────────────────────────

sealed class RegistrationActionState {
    object Idle : RegistrationActionState()
    object Loading : RegistrationActionState()
    data class Success(val message: String) : RegistrationActionState()
    data class Error(val message: String) : RegistrationActionState()
}

sealed class VoteActionState {
    object Idle : VoteActionState()
    object Loading : VoteActionState()
    data class Success(val message: String, val vote: VoteDto) : VoteActionState()
    data class Error(val message: String) : VoteActionState()
}

/**
 * ViewModel único para toda la sesión del participante (app UCSM_Conecta).
 * Centraliza: perfil, congresos, cronograma, asistencias, refrigerios, comentarios,
 * inscripciones a presentaciones y votación por estrellas.
 */
class MeViewModel(
    private val getStudentProfileUseCase: GetStudentProfileUseCase,
    private val getCongressesUseCase: GetCongressesUseCase,
    private val getCongressScheduleUseCase: GetCongressScheduleUseCase,
    private val getAttendancesUseCase: GetAttendancesUseCase,
    private val getRefreshmentsUseCase: GetRefreshmentsUseCase,
    private val getLiveCommentsUseCase: GetLiveCommentsUseCase,
    private val postLiveCommentUseCase: PostLiveCommentUseCase,
    private val deleteCommentUseCase: DeleteCommentUseCase,
    private val registerToPresentationUseCase: RegisterToPresentationUseCase,
    private val cancelRegistrationUseCase: CancelRegistrationUseCase,
    private val votePresentationUseCase: VotePresentationUseCase,
    private val webSocketCommentsClient: org.ucsmconecta.core.network.WebSocketCommentsClient? = null,
    private val tokenStorage: TokenStorage? = null,
    private val apiService: ApiService? = null
) : ViewModel() {

    init {
        observeWebSocketComments()
    }

    private fun observeWebSocketComments() {
        if (webSocketCommentsClient == null) return
        viewModelScope.launch {
            webSocketCommentsClient.eventsFlow.collect { event ->
                handleRealtimeCommentEvent(event)
            }
        }
        viewModelScope.launch {
            webSocketCommentsClient.registrationEventsFlow.collect { event ->
                handleRealtimeRegistrationEvent(event)
            }
        }
    }

    private fun handleRealtimeRegistrationEvent(event: org.ucsmconecta.data.model.me.PresentationRegistrationSocketEventDto) {
        val currentSchedule = (_scheduleState.value as? ApiResult.Success)?.data ?: return
        val updatedDays = currentSchedule.days.map { day ->
            val updatedBlocks = day.blocks.map { block ->
                val updatedSessions = block.sessions.map { session ->
                    if (session.code.equals(event.sessionCode, ignoreCase = true)) {
                        // Si la inscripción del participante actual coincide con la que fue cancelada en el panel,
                        // la desvinculamos inmediatamente para que el botón vuelva a "+ Inscribirme a esta ponencia"
                        val isMyRegCancelled = event.registrationCode != null &&
                                session.myRegistration?.code.equals(event.registrationCode, ignoreCase = true)

                        val updatedMyRegistration = if (isMyRegCancelled) null else session.myRegistration

                        session.copy(
                            registeredCount = event.registeredCount,
                            myRegistration = updatedMyRegistration
                        )
                    } else {
                        session
                    }
                }
                block.copy(sessions = updatedSessions)
            }
            day.copy(blocks = updatedBlocks)
        }
        _scheduleState.value = ApiResult.Success(currentSchedule.copy(days = updatedDays))
    }

    private fun handleRealtimeCommentEvent(event: org.ucsmconecta.data.model.me.CongressCommentSocketEventDto) {
        val currentList = (_commentsState.value as? ApiResult.Success)?.data ?: emptyList()
        val incoming = event.comment

        val updatedList = when (event.type) {
            "CREATED" -> {
                if (currentList.any { it.code == incoming.code }) {
                    currentList
                } else if (incoming.parentCommentCode != null) {
                    currentList.map { parent ->
                        if (parent.code == incoming.parentCommentCode) {
                            val existingReplies = parent.replies.filterNot { it.code == incoming.code }
                            parent.copy(replies = existingReplies + incoming)
                        } else {
                            parent
                        }
                    }
                } else {
                    currentList + incoming
                }
            }
            "UPDATED" -> {
                currentList.map { comment ->
                    if (comment.code == incoming.code) {
                        incoming
                    } else if (comment.replies.any { it.code == incoming.code }) {
                        comment.copy(replies = comment.replies.map { if (it.code == incoming.code) incoming else it })
                    } else {
                        comment
                    }
                }
            }
            "DELETED" -> {
                currentList.map { comment ->
                    if (comment.code == incoming.code) {
                        comment.copy(content = null, isActive = false)
                    } else if (comment.replies.any { it.code == incoming.code }) {
                        comment.copy(replies = comment.replies.map { if (it.code == incoming.code) it.copy(content = null, isActive = false) else it })
                    } else {
                        comment
                    }
                }
            }
            else -> currentList
        }

        _commentsState.value = ApiResult.Success(updatedList)
    }

    // ── Estado de expiración de sesión y logout ──────────────────────────────
    private val _isSessionExpired = MutableStateFlow(false)
    val isSessionExpired: StateFlow<Boolean> = _isSessionExpired.asStateFlow()

    // ── Perfil ────────────────────────────────────────────────────────────────
    private val _profileState = MutableStateFlow<ApiResult<MeProfileDto>>(ApiResult.Loading)
    val profileState: StateFlow<ApiResult<MeProfileDto>> = _profileState.asStateFlow()

    // ── Congresos ─────────────────────────────────────────────────────────────
    private val _congressesState = MutableStateFlow<ApiResult<List<MeCongressDto>>>(ApiResult.Loading)
    val congressesState: StateFlow<ApiResult<List<MeCongressDto>>> = _congressesState.asStateFlow()

    /** Código del congreso activo seleccionado automáticamente. */
    private val _activeCongress = MutableStateFlow<MeCongressDto?>(null)
    val activeCongress: StateFlow<MeCongressDto?> = _activeCongress.asStateFlow()

    // ── Cronograma ────────────────────────────────────────────────────────────
    private val _scheduleState = MutableStateFlow<ApiResult<MeScheduleDto>>(ApiResult.Loading)
    val scheduleState: StateFlow<ApiResult<MeScheduleDto>> = _scheduleState.asStateFlow()

    // ── Asistencias ───────────────────────────────────────────────────────────
    private val _attendancesState = MutableStateFlow<ApiResult<List<MyAttendanceDto>>>(ApiResult.Loading)
    val attendancesState: StateFlow<ApiResult<List<MyAttendanceDto>>> = _attendancesState.asStateFlow()

    // ── Refrigerios ───────────────────────────────────────────────────────────
    private val _refreshmentsState = MutableStateFlow<ApiResult<List<MyRefreshmentDto>>>(ApiResult.Loading)
    val refreshmentsState: StateFlow<ApiResult<List<MyRefreshmentDto>>> = _refreshmentsState.asStateFlow()

    // ── Comentarios ───────────────────────────────────────────────────────────
    private val _commentsState = MutableStateFlow<ApiResult<List<MeCommentDto>>>(ApiResult.Loading)
    val commentsState: StateFlow<ApiResult<List<MeCommentDto>>> = _commentsState.asStateFlow()

    // ── Acciones de comentarios ───────────────────────────────────────────────
    /** Código del comentario que se está eliminando (null si no hay ninguno en curso). */
    private val _deletingCommentCode = MutableStateFlow<String?>(null)
    val deletingCommentCode: StateFlow<String?> = _deletingCommentCode.asStateFlow()

    private val _isPostingComment = MutableStateFlow(false)
    val isPostingComment: StateFlow<Boolean> = _isPostingComment.asStateFlow()

    private val _postCommentResult = MutableStateFlow<Boolean?>(null)
    val postCommentResult: StateFlow<Boolean?> = _postCommentResult.asStateFlow()

    // ── Inscripción a Presentaciones ──────────────────────────────────────────
    private val _registrationActionState = MutableStateFlow<RegistrationActionState>(RegistrationActionState.Idle)
    val registrationActionState: StateFlow<RegistrationActionState> = _registrationActionState.asStateFlow()

    // ── Votación por Estrellas ────────────────────────────────────────────────
    private val _voteActionState = MutableStateFlow<VoteActionState>(VoteActionState.Idle)
    val voteActionState: StateFlow<VoteActionState> = _voteActionState.asStateFlow()

    /**
     * Mapa de sessionCode -> VoteDto para rastrear votos ya emitidos.
     * Clave: sessionCode de la presentación; Valor: voto registrado.
     */
    private val _myVotesMap = MutableStateFlow<Map<String, VoteDto>>(emptyMap())
    val myVotesMap: StateFlow<Map<String, VoteDto>> = _myVotesMap.asStateFlow()

    private fun checkUnauthorized(error: Throwable) {
        if (error is UnauthorizedException) {
            viewModelScope.launch {
                tokenStorage?.clear()
                _isSessionExpired.value = true
            }
        }
    }

    /**
     * Cierre de sesión completo (Logout):
     * Revoca tokens en el servidor de autorización, limpia almacenamiento local seguro
     * y notifica expiración para redirigir al Login.
     */
    fun logout() {
        viewModelScope.launch {
            try {
                val refreshToken = tokenStorage?.getRefreshToken()
                if (!refreshToken.isNullOrBlank() && apiService != null) {
                    apiService.revokeOAuthToken(refreshToken)
                }
            } catch (_: Exception) {
                // Ignorar fallos de red al revocar token durante logout
            } finally {
                tokenStorage?.clear()
                // Cerrar sesión borra la contraseña guardada en el teléfono; el usuario se conserva para precargarlo
                try { getCredentialStore().forgetPassword() } catch (_: Exception) {}
                _isSessionExpired.value = true
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Carga inicial: perfil → congresos → datos del congreso activo
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Punto de entrada: carga perfil y congresos en paralelo.
     * Una vez obtenidos los congresos, selecciona el activo y carga el resto.
     */
    fun loadAll() {
        loadProfile()
        loadCongresses()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _profileState.value = ApiResult.Loading
            getStudentProfileUseCase()
                .onSuccess { _profileState.value = ApiResult.Success(it) }
                .onFailure {
                    _profileState.value = ApiResult.Error(it)
                    checkUnauthorized(it)
                }
        }
    }

    fun loadCongresses() {
        viewModelScope.launch {
            _congressesState.value = ApiResult.Loading
            getCongressesUseCase()
                .onSuccess { list ->
                    _congressesState.value = ApiResult.Success(list)
                    // Seleccionar el primer congreso activo automáticamente
                    val active = list.firstOrNull { it.congress.isActive }
                        ?: list.firstOrNull()
                    _activeCongress.value = active
                    if (active != null) {
                        val code = active.congress.code
                        loadSchedule(code)
                        loadAttendances(code)
                        loadRefreshments(code)
                        loadComments(code)
                        loadVotes(code)
                    } else {
                        _scheduleState.value = ApiResult.Success(MeScheduleDto(congress = MeScheduleDto.CongressHeaderDto("", "", ""), days = emptyList()))
                        _attendancesState.value = ApiResult.Success(emptyList())
                        _refreshmentsState.value = ApiResult.Success(emptyList())
                        _commentsState.value = ApiResult.Success(emptyList())
                    }
                }
                .onFailure { error ->
                    _congressesState.value = ApiResult.Error(error)
                    _scheduleState.value = ApiResult.Error(error)
                    _attendancesState.value = ApiResult.Error(error)
                    _refreshmentsState.value = ApiResult.Error(error)
                    _commentsState.value = ApiResult.Error(error)
                    checkUnauthorized(error)
                }
        }
    }

    fun loadSchedule(congressCode: String) {
        viewModelScope.launch {
            _scheduleState.value = ApiResult.Loading
            getCongressScheduleUseCase(congressCode)
                .onSuccess { _scheduleState.value = ApiResult.Success(it) }
                .onFailure {
                    _scheduleState.value = ApiResult.Error(it)
                    checkUnauthorized(it)
                }
        }
    }

    fun loadAttendances(congressCode: String) {
        viewModelScope.launch {
            _attendancesState.value = ApiResult.Loading
            getAttendancesUseCase(congressCode)
                .onSuccess {
                    _attendancesState.value = ApiResult.Success(it)
                    loadVotes(congressCode)
                }
                .onFailure {
                    _attendancesState.value = ApiResult.Error(it)
                    checkUnauthorized(it)
                }
        }
    }

    fun loadVotes(congressCode: String) {
        viewModelScope.launch {
            val result = apiService?.obtenerMisVotos(congressCode) ?: return@launch
            result.onSuccess { votesList ->
                val map = mutableMapOf<String, VoteDto>()
                votesList.forEach { v ->
                    val voteDto = VoteDto(
                        code = v.code,
                        score = v.score,
                        createdAt = v.createdAt,
                        updatedAt = v.updatedAt,
                        attendanceCode = v.attendance.code
                    )
                    v.attendance.sessionCode?.let { sessionCode ->
                        if (sessionCode.isNotBlank()) {
                            map[sessionCode] = voteDto
                        }
                    }
                    if (v.attendance.code.isNotBlank()) {
                        map[v.attendance.code] = voteDto
                    }
                }
                _myVotesMap.value = map
            }.onFailure {
                checkUnauthorized(it)
            }
        }
    }

    fun loadRefreshments(congressCode: String) {
        viewModelScope.launch {
            _refreshmentsState.value = ApiResult.Loading
            getRefreshmentsUseCase(congressCode)
                .onSuccess { _refreshmentsState.value = ApiResult.Success(it) }
                .onFailure {
                    _refreshmentsState.value = ApiResult.Error(it)
                    checkUnauthorized(it)
                }
        }
    }

    /**
     * Carga comentarios del congreso activo e inicia escucha WebSocket en tiempo real.
     */
    /**
     * @param silent si es true, no pasa por el estado Loading: la lista actual sigue visible
     * mientras se actualiza (se usa al publicar un comentario).
     */
    fun loadComments(congressCode: String, silent: Boolean = false) {
        webSocketCommentsClient?.connect(congressCode)
        viewModelScope.launch {
            if (!silent) _commentsState.value = ApiResult.Loading
            getLiveCommentsUseCase(congressCode)
                .onSuccess { _commentsState.value = ApiResult.Success(it) }
                .onFailure {
                    _commentsState.value = ApiResult.Error(it)
                    checkUnauthorized(it)
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        webSocketCommentsClient?.disconnect()
    }

    fun postComment(content: String, parentCode: String? = null, onSuccess: () -> Unit = {}) {
        val congressCode = _activeCongress.value?.congress?.code ?: return
        // Evita envíos duplicados mientras hay uno en curso
        if (_isPostingComment.value) return
        _isPostingComment.value = true
        viewModelScope.launch {
            try {
                postLiveCommentUseCase(congressCode, content, parentCode)
                    .onSuccess {
                        _postCommentResult.value = true
                        onSuccess()
                        loadComments(congressCode, silent = true)
                    }
                    .onFailure {
                        _postCommentResult.value = false
                        checkUnauthorized(it)
                    }
            } finally {
                _isPostingComment.value = false
            }
        }
    }

    fun deleteComment(commentCode: String) {
        val congressCode = _activeCongress.value?.congress?.code ?: return
        // Un solo borrado a la vez
        if (_deletingCommentCode.value != null) return
        _deletingCommentCode.value = commentCode
        viewModelScope.launch {
            try {
                deleteCommentUseCase(congressCode, commentCode)
                    .onSuccess { loadComments(congressCode, silent = true) }
                    .onFailure { checkUnauthorized(it) }
            } finally {
                _deletingCommentCode.value = null
            }
        }
    }

    /** Refresca todos los datos del congreso activo. */
    fun refreshAll() {
        loadProfile()
        val active = _activeCongress.value
        if (active != null) {
            val code = active.congress.code
            loadSchedule(code)
            loadAttendances(code)
            loadRefreshments(code)
            loadComments(code)
            loadVotes(code)
        } else {
            loadCongresses()
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Inscripción a Presentaciones
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Inscribe al participante en una sesión de presentación.
     * Requiere el participantCongressCode del congreso activo.
     */
    fun registerToPresentation(sessionCode: String) {
        val congress = _activeCongress.value ?: return
        val congressCode = congress.congress.code
        val participantCongressCode = congress.participantCongressCode

        viewModelScope.launch {
            _registrationActionState.value = RegistrationActionState.Loading
            registerToPresentationUseCase(
                congressCode = congressCode,
                participantCongressCode = participantCongressCode,
                sessionCode = sessionCode
            )
                .onSuccess {
                    _registrationActionState.value = RegistrationActionState.Success(
                        "¡Te has inscrito exitosamente a la presentación!"
                    )
                    // Recargar cronograma para reflejar el badge de inscripción
                    loadSchedule(congressCode)
                }
                .onFailure { error ->
                    _registrationActionState.value = RegistrationActionState.Error(
                        error.message ?: "No se pudo completar la inscripción"
                    )
                    checkUnauthorized(error)
                }
        }
    }

    /**
     * Cancela la inscripción activa a una presentación.
     */
    fun cancelRegistration(registrationCode: String) {
        val congress = _activeCongress.value ?: return
        val congressCode = congress.congress.code
        val participantCongressCode = congress.participantCongressCode

        viewModelScope.launch {
            _registrationActionState.value = RegistrationActionState.Loading
            cancelRegistrationUseCase(
                congressCode = congressCode,
                participantCongressCode = participantCongressCode,
                registrationCode = registrationCode
            )
                .onSuccess {
                    _registrationActionState.value = RegistrationActionState.Success(
                        "Inscripción cancelada correctamente."
                    )
                    loadSchedule(congressCode)
                }
                .onFailure { error ->
                    _registrationActionState.value = RegistrationActionState.Error(
                        error.message ?: "No se pudo cancelar la inscripción"
                    )
                    checkUnauthorized(error)
                }
        }
    }

    /** Restablece el estado de acción de inscripción a Idle. */
    fun clearRegistrationActionState() {
        _registrationActionState.value = RegistrationActionState.Idle
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Votación por Estrellas
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Crea o actualiza el voto para una presentación.
     * @param attendanceCode Código de la asistencia registrada.
     * @param sessionCode Código de la sesión (para actualizar el mapa de votos).
     * @param score Puntuación de 1 a 5.
     * @param existingVoteCode Si ya existe un voto, su código para actualizarlo.
     */
    fun votePresentation(
        attendanceCode: String,
        sessionCode: String,
        score: Int,
        existingVoteCode: String? = null
    ) {
        val congressCode = _activeCongress.value?.congress?.code ?: return

        viewModelScope.launch {
            _voteActionState.value = VoteActionState.Loading

            val result = if (existingVoteCode != null) {
                votePresentationUseCase.update(
                    congressCode = congressCode,
                    voteCode = existingVoteCode,
                    score = score,
                    attendanceCode = attendanceCode
                )
            } else {
                votePresentationUseCase.create(
                    congressCode = congressCode,
                    attendanceCode = attendanceCode,
                    score = score
                )
            }

            result
                .onSuccess { voteDto ->
                    // Actualizar el mapa local de votos (sessionCode → VoteDto)
                    val updated = _myVotesMap.value.toMutableMap()
                    updated[sessionCode] = voteDto
                    _myVotesMap.value = updated

                    val stars = "★".repeat(score) + "☆".repeat(5 - score)
                    _voteActionState.value = VoteActionState.Success(
                        message = "¡Gracias por tu calificación! $stars ($score/5)",
                        vote = voteDto
                    )
                }
                .onFailure { error ->
                    _voteActionState.value = VoteActionState.Error(
                        error.message ?: "No se pudo registrar el voto"
                    )
                    checkUnauthorized(error)
                }
        }
    }

    /** Restablece el estado de acción de votación a Idle. */
    fun clearVoteActionState() {
        _voteActionState.value = VoteActionState.Idle
    }

    // ── Estado de Imagen QR ───────────────────────────────────────────────────
    private val _qrImageState = MutableStateFlow<ApiResult<ByteArray>>(ApiResult.Loading)
    val qrImageState: StateFlow<ApiResult<ByteArray>> = _qrImageState.asStateFlow()

    fun loadQrImage(congressCode: String) {
        if (apiService == null) return
        viewModelScope.launch {
            _qrImageState.value = ApiResult.Loading
            val res = apiService.obtenerQrImageBytes(congressCode)
            res.onSuccess { bytes ->
                _qrImageState.value = ApiResult.Success(bytes)
            }.onFailure { ex ->
                _qrImageState.value = ApiResult.Error(ex)
                checkUnauthorized(ex)
            }
        }
    }
}
