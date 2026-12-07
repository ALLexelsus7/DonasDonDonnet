package com.example.donasdondonnet.ui.screens.staff.promotions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.PromotionField
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import com.example.donasdondonnet.domain.repository.PromotionRepository
import com.example.donasdondonnet.domain.usecase.SendPromotionUseCase
import com.example.donasdondonnet.domain.usecase.StaffRuleException
import com.example.donasdondonnet.ui.screens.staff.StaffMessage
import com.example.donasdondonnet.ui.screens.staff.toStaffMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PromotionsViewModel(
    private val promotionRepository: PromotionRepository,
    private val preferencesRepository: PreferencesRepository,
    private val sendPromotion: SendPromotionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PromotionsUiState())
    val uiState: StateFlow<PromotionsUiState> = _uiState.asStateFlow()

    private val _events = Channel<PromotionsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            promotionRepository.observePromotions()
                // Sin conexión a Firestore la pantalla sigue funcionando; solo no hay historial.
                .catch { emit(emptyList()) }
                .collect { promotions ->
                    _uiState.update { it.copy(isHistoryLoading = false, history = promotions) }
                }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, errors = it.errors - PromotionField.TITLE) }
    }

    fun onBodyChange(value: String) {
        _uiState.update { it.copy(body = value, errors = it.errors - PromotionField.BODY) }
    }

    fun onTemplateSelected(title: String, body: String) {
        _uiState.update { it.copy(title = title, body = body, errors = emptyMap()) }
    }

    fun onSend() {
        val state = _uiState.value
        if (state.isSending) return
        _uiState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            val userId = preferencesRepository.observeActiveUserId().first()
            sendPromotion(state.title, state.body, userId)
                .onSuccess {
                    _uiState.update { it.copy(isSending = false, title = "", body = "", errors = emptyMap()) }
                    _events.send(PromotionsEvent.ShowMessage(StaffMessage.Res(R.string.promotions_sent)))
                }
                .onFailure { error ->
                    val fieldErrors = (error as? StaffRuleException.InvalidPromotion)?.errors.orEmpty()
                    _uiState.update { it.copy(isSending = false, errors = fieldErrors) }
                    _events.send(PromotionsEvent.ShowMessage(error.toStaffMessage()))
                }
        }
    }
}
