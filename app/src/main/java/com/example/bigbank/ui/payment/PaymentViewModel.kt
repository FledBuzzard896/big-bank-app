package com.example.bigbank.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.Account
import com.example.bigbank.data.database.entities.Template
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PaymentState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

class PaymentViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    val accounts: StateFlow<List<Account>> = repository.getAccounts(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val templates: StateFlow<List<Template>> = repository.getTemplates(userId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _state = MutableStateFlow(PaymentState())
    val state: StateFlow<PaymentState> = _state

    // Оплата услуги
    fun pay(
        accountId: Long,
        serviceName: String,
        category: String,
        details: String,
        amountRub: String,
        saveAsTemplate: Boolean
    ) {
        val amountDouble = amountRub.toDoubleOrNull()
        if (amountDouble == null || amountDouble <= 0) {
            _state.value = PaymentState(error = "Некорректная сумма")
            return
        }
        val amountInCents = (amountDouble * 100).toLong()

        _state.value = PaymentState(isLoading = true)
        viewModelScope.launch {
            val result = repository.payService(accountId, serviceName, category, amountInCents)
            if (result.isSuccess) {
                if (saveAsTemplate) {
                    repository.saveTemplate(userId, serviceName, details)
                }
                _state.value = PaymentState(isSuccess = true)
            } else {
                _state.value = PaymentState(error = result.exceptionOrNull()?.message)
            }
        }
    }

    // Удаление шаблона
    fun deleteTemplate(template: Template) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
        }
    }
}