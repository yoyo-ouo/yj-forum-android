package top.crazying.forum.feature.home

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.mvi.MviViewModel
import top.crazying.forum.data.repository.GuildLoadException
import top.crazying.forum.data.repository.GuildRepository

class HomeViewModel(
    private val repository: GuildRepository,
) : MviViewModel<HomeUiState, HomeIntent, HomeEffect>(HomeUiState()) {

    init {
        onIntent(HomeIntent.Load)
    }

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.Load, HomeIntent.Refresh -> load()
        }
    }

    private fun load() {
        if (currentState.isLoading) return
        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            repository.fetchGuilds()
                .onSuccess { guilds ->
                    setState { copy(isLoading = false, guilds = guilds) }
                }
                .onFailure { error ->
                    val kind = if (error is GuildLoadException) HomeError.Server else HomeError.Network
                    setState {
                        copy(isLoading = false, error = kind)
                    }
                    emitEffect(HomeEffect.ShowMessage(HomeMessage.LoadFailed))
                }
        }
    }
}
