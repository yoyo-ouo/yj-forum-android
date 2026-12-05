package top.crazying.forum.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import top.crazying.forum.data.repository.GuildRepository

class HomeViewModelFactory(
    private val repository: GuildRepository,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
