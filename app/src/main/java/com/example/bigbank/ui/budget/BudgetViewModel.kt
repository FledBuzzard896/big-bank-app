package com.example.bigbank.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.BudgetCategory
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetUiModel(
    val budget: BudgetCategory,
    val spentAmount: Long
)

class BudgetViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    // Лимиты + расходы по категориям
    val budgetsState: StateFlow<List<BudgetUiModel>> = combine(
        repository.getBudgets(userId),
        repository.getAllTransactionsByDate(userId)
    ) { budgets, transactions ->
        budgets.map { budget ->
            val spent = transactions
                .filter {
                    (it.category == budget.categoryName || it.counterparty == budget.categoryName)
                            && it.amount < 0
                }
                .sumOf { -it.amount }

            BudgetUiModel(budget, spent)
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addBudget(categoryName: String, limitRub: String) {
        if (categoryName.isNotBlank() && limitRub.isNotBlank()) {
            viewModelScope.launch {
                repository.saveBudget(userId, categoryName, limitRub)
            }
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudget(id)
        }
    }
}