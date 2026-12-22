package com.example.bigbank.ui.loan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.Account
import com.example.bigbank.data.database.entities.Loan
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoanState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

class LoanViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    val accounts: StateFlow<List<Account>> = repository.getAccounts(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val loans: StateFlow<List<Loan>> = repository.getLoans(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _state = MutableStateFlow(LoanState())
    val state: StateFlow<LoanState> = _state

    // Оформление кредита
    fun issueLoan(accountId: Long, amountRub: String, termMonths: Int, rate: Double) {
        val amountDouble = amountRub.toDoubleOrNull()
        if (amountDouble == null || amountDouble <= 0) {
            _state.value = LoanState(error = "Некорректная сумма")
            return
        }
        val amountInCents = (amountDouble * 100).toLong()

        _state.value = LoanState(isLoading = true)
        viewModelScope.launch {
            val result = repository.issueLoan(accountId, userId, amountInCents, rate, termMonths)
            if (result.isSuccess) {
                _state.value = LoanState(isSuccess = true)
            } else {
                _state.value = LoanState(error = result.exceptionOrNull()?.message)
            }
        }
    }

    // Погашение кредита
    fun repayLoan(loan: Loan, accountId: Long) {
        _state.value = LoanState(isLoading = true)
        viewModelScope.launch {
            val result = repository.repayLoan(loan, accountId)
            if (result.isSuccess) {
                _state.value = LoanState(isSuccess = true)
            } else {
                _state.value = LoanState(error = result.exceptionOrNull()?.message)
            }
        }
    }
}