package com.example.bigbank.ui.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.Account
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TransferState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

class TransferViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    val accounts: StateFlow<List<Account>> = repository.getAccounts(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _state = MutableStateFlow(TransferState())
    val state: StateFlow<TransferState> = _state

    // Внешний перевод по номеру телефона или карты
    fun transfer(fromAccountId: Long, recipient: String, amountRub: String) {
        if (recipient.isBlank()) {
            _state.value = TransferState(error = "Введите получателя")
            return
        }

        val amountDouble = amountRub.toDoubleOrNull()
        if (amountDouble == null || amountDouble <= 0) {
            _state.value = TransferState(error = "Некорректная сумма")
            return
        }

        val amountInCents = (amountDouble * 100).toLong()
        _state.value = TransferState(isLoading = true)

        viewModelScope.launch {
            val result = repository.transferExternal(fromAccountId, recipient, amountInCents)
            if (result.isSuccess) {
                _state.value = TransferState(isSuccess = true)
            } else {
                _state.value = TransferState(error = result.exceptionOrNull()?.message)
            }
        }
    }
}