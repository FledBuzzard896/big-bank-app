package com.example.bigbank.ui.deposit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.Account
import com.example.bigbank.data.database.entities.Deposit
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DepositState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

class DepositViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    val accounts: StateFlow<List<Account>> = repository.getAccounts(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val deposits: StateFlow<List<Deposit>> = repository.getDeposits(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _state = MutableStateFlow(DepositState())
    val state: StateFlow<DepositState> = _state

    // Открыть вклад
    fun openDeposit(accountId: Long, amountRub: String, termMonths: Int, rate: Double) {
        val amountDouble = amountRub.toDoubleOrNull()
        if (amountDouble == null || amountDouble <= 0) {
            _state.value = DepositState(error = "Некорректная сумма")
            return
        }
        val amountInCents = (amountDouble * 100).toLong()

        _state.value = DepositState(isLoading = true)
        viewModelScope.launch {
            val result = repository.openDeposit(accountId, userId, amountInCents, rate, termMonths)
            if (result.isSuccess) {
                _state.value = DepositState(isSuccess = true)
            } else {
                _state.value = DepositState(error = result.exceptionOrNull()?.message)
            }
        }
    }

    // Закрыть вклад
    fun closeDeposit(deposit: Deposit, accountId: Long, isEarlyClose: Boolean) {
        viewModelScope.launch {
            repository.closeDeposit(deposit, accountId, isEarlyClose)
        }
    }
}