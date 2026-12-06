package com.example.donasdondonnet.ui.screens.customer.home

import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.domain.model.StoreStory
import com.example.donasdondonnet.domain.model.User

data class HomeUiState(
    val currentUser: User? = null,
    val storeStories: List<StoreStory> = emptyList(),
    val activeSeasons: List<Season> = emptyList(),
    val popularProducts: List<Product> = emptyList(),
    val selectedStory: StoreStory? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

sealed interface HomeEvent {
    data class ShowSnackbar(val message: String) : HomeEvent
    data object NavigateToMenu : HomeEvent
}
