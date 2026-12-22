package com.example.bigbank.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.Transaction
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

enum class SortType {
    BY_DATE, BY_AMOUNT
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    private val _sortType = MutableStateFlow(SortType.BY_DATE)
    val sortType: StateFlow<SortType> = _sortType

    // Переключаем запрос в зависимости от сортировки
    val transactions: StateFlow<List<Transaction>> = _sortType
        .flatMapLatest { sort ->
            when (sort) {
                SortType.BY_DATE -> repository.getAllTransactionsByDate(userId)
                SortType.BY_AMOUNT -> repository.getAllTransactionsByAmount(userId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun toggleSort() {
        _sortType.value = if (_sortType.value == SortType.BY_DATE) {
            SortType.BY_AMOUNT
        } else {
            SortType.BY_DATE
        }
    }
}