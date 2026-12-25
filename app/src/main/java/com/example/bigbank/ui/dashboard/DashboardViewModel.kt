package com.example.bigbank.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.Account
import com.example.bigbank.data.database.entities.Loan
import com.example.bigbank.data.database.entities.Transaction
import com.example.bigbank.data.database.entities.User
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TopUpUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

class DashboardViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user

    val accounts: StateFlow<List<Account>> = repository.getAccounts(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val recentTransactions: StateFlow<List<Transaction>> = repository.getRecentTransactions(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val loans: StateFlow<List<Loan>> = repository.getLoans(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _topUpState = MutableStateFlow(TopUpUiState())
    val topUpState: StateFlow<TopUpUiState> = _topUpState

    init {
        viewModelScope.launch {
            _user.value = repository.getUser(userId)
        }
    }

    // Общий баланс по счетам
    val totalBalance: StateFlow<Long> = accounts.map { list ->
        list.sumOf { it.balance }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    // Общий долг по кредитам
    val totalLoanDebt: StateFlow<Long> = loans.map { list ->
        list.sumOf { it.remainingDebt }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    // Пополнение счёта
    fun topUp(amountRub: String) {
        val amountDouble = amountRub.toDoubleOrNull()
        if (amountDouble == null || amountDouble <= 0) {
            _topUpState.value = TopUpUiState(error = "Введите сумму больше нуля")
            return
        }
        if (amountDouble > 100_000_000.0) {
            _topUpState.value = TopUpUiState(error = "Максимальная сумма пополнения 100 000 000 ₽")
            return
        }
        val account = accounts.value.firstOrNull()
        if (account == null) {
            _topUpState.value = TopUpUiState(error = "Счет не найден")
            return
        }

        val amountInCents = (amountDouble * 100).toLong()
        _topUpState.value = TopUpUiState(isLoading = true)

        viewModelScope.launch {
            val result = repository.topUpBalance(account.id, amountInCents)
            if (result.isSuccess) {
                _topUpState.value = TopUpUiState(isSuccess = true)
            } else {
                _topUpState.value = TopUpUiState(
                    error = result.exceptionOrNull()?.message ?: "Ошибка пополнения"
                )
            }
        }
    }

    fun resetTopUpState() {
        _topUpState.value = TopUpUiState()
    }
}