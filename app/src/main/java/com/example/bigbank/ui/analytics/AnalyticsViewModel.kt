package com.example.bigbank.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.math.abs

data class ChartData(
    val category: String,
    val amount: Float,
    val operationCount: Int
)

data class AnalyticsState(
    val data: List<ChartData> = emptyList(),
    val totalExpenses: Float = 0f
)

class AnalyticsViewModel(
    private val repository: BankRepository,
    private val userId: Long
) : ViewModel() {

    val state: StateFlow<AnalyticsState> = repository.getAllTransactionsByDate(userId)
        .map { transactions ->
            val expensesOnly = transactions.filter { it.amount < 0 }

            val chartData = expensesOnly
                .groupBy { it.category }
                .map { (category, txs) ->
                    val displayCategory =
                        if (category == "Оплата услуг") "Коммунальные услуги" else category
                    val totalAmount = txs.sumOf { abs(it.amount) }.toFloat() / 100f

                    ChartData(
                        category = displayCategory,
                        amount = totalAmount,
                        operationCount = txs.size
                    )
                }
                .sortedByDescending { it.amount }

            val total = chartData.sumOf { it.amount.toDouble() }.toFloat()

            AnalyticsState(
                data = chartData,
                totalExpenses = total
            )
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, AnalyticsState())
}