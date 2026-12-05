package top.crazying.forum.feature.home

import top.crazying.forum.core.mvi.UiEffect
import top.crazying.forum.core.mvi.UiIntent
import top.crazying.forum.core.mvi.UiState
import top.crazying.forum.domain.model.Guild

data class HomeUiState(
    val isLoading: Boolean = false,
    val guilds: List<Guild> = emptyList(),
    val error: HomeError? = null,
) : UiState

sealed interface HomeError {
    data object Network : HomeError
    data object Server : HomeError
}

sealed interface HomeMessage {
    data object LoadFailed : HomeMessage
}

sealed interface HomeIntent : UiIntent {
    data object Load : HomeIntent
    data object Refresh : HomeIntent
}

sealed interface HomeEffect : UiEffect {
    data class ShowMessage(val message: HomeMessage) : HomeEffect
}
