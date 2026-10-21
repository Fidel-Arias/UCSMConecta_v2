package org.ucsmconecta.di

import io.ktor.client.HttpClient
import org.ucsmconecta.core.network.createHttpClient
import org.ucsmconecta.core.security.TokenStorage
import org.ucsmconecta.data.network.ApiService
import org.ucsmconecta.data.repository.MeRepositoryImpl
import org.ucsmconecta.domain.repository.MeRepository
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
import org.ucsmconecta.ui.viewmodel.MeViewModel

/**
 * Contenedor de inyección de dependencias para UCSM_Conecta.
 * Instanciado una vez por sesión desde MyApplication / LoginActivity.
 */
class AppModule(
    val tokenStorage: TokenStorage
) {
    // ── Red ───────────────────────────────────────────────────────────────────
    val httpClient: HttpClient by lazy {
        createHttpClient(tokenStorage)
    }

    val apiService: ApiService by lazy {
        ApiService(httpClient, tokenStorage)
    }

    // ── Repositorio ───────────────────────────────────────────────────────────
    val meRepository: MeRepository by lazy {
        MeRepositoryImpl(apiService)
    }

    // ── UseCases ──────────────────────────────────────────────────────────────
    val getStudentProfileUseCase: GetStudentProfileUseCase by lazy {
        GetStudentProfileUseCase(meRepository)
    }

    val getCongressesUseCase: GetCongressesUseCase by lazy {
        GetCongressesUseCase(meRepository)
    }

    val getCongressScheduleUseCase: GetCongressScheduleUseCase by lazy {
        GetCongressScheduleUseCase(meRepository)
    }

    val getAttendancesUseCase: GetAttendancesUseCase by lazy {
        GetAttendancesUseCase(meRepository)
    }

    val getRefreshmentsUseCase: GetRefreshmentsUseCase by lazy {
        GetRefreshmentsUseCase(meRepository)
    }

    val getLiveCommentsUseCase: GetLiveCommentsUseCase by lazy {
        GetLiveCommentsUseCase(meRepository)
    }

    val postLiveCommentUseCase: PostLiveCommentUseCase by lazy {
        PostLiveCommentUseCase(meRepository)
    }

    val deleteCommentUseCase: DeleteCommentUseCase by lazy {
        DeleteCommentUseCase(meRepository)
    }

    val registerToPresentationUseCase: RegisterToPresentationUseCase by lazy {
        RegisterToPresentationUseCase(meRepository)
    }

    val cancelRegistrationUseCase: CancelRegistrationUseCase by lazy {
        CancelRegistrationUseCase(meRepository)
    }

    val votePresentationUseCase: VotePresentationUseCase by lazy {
        VotePresentationUseCase(meRepository)
    }

    val webSocketCommentsClient: org.ucsmconecta.core.network.WebSocketCommentsClient by lazy {
        org.ucsmconecta.core.network.WebSocketCommentsClient(httpClient, tokenStorage)
    }

    // ── ViewModel ─────────────────────────────────────────────────────────────
    val meViewModel: MeViewModel by lazy {
        MeViewModel(
            getStudentProfileUseCase      = getStudentProfileUseCase,
            getCongressesUseCase          = getCongressesUseCase,
            getCongressScheduleUseCase    = getCongressScheduleUseCase,
            getAttendancesUseCase         = getAttendancesUseCase,
            getRefreshmentsUseCase        = getRefreshmentsUseCase,
            getLiveCommentsUseCase        = getLiveCommentsUseCase,
            postLiveCommentUseCase        = postLiveCommentUseCase,
            deleteCommentUseCase          = deleteCommentUseCase,
            registerToPresentationUseCase = registerToPresentationUseCase,
            cancelRegistrationUseCase     = cancelRegistrationUseCase,
            votePresentationUseCase       = votePresentationUseCase,
            webSocketCommentsClient       = webSocketCommentsClient,
            tokenStorage                  = tokenStorage,
            apiService                    = apiService
        )
    }
}
