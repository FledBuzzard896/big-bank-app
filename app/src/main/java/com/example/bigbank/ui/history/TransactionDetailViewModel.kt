package com.example.bigbank.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.Transaction
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TransactionDetailViewModel(
    private val repository: BankRepository,
    private val transactionId: Long
) : ViewModel() {

    private val _transaction = MutableStateFlow<Transaction?>(null)
    val transaction: StateFlow<Transaction?> = _transaction

    init {
        viewModelScope.launch {
            _transaction.value = repository.getTransactionById(transactionId)
        }
    }
}