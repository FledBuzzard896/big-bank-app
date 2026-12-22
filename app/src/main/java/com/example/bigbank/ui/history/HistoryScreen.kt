package com.example.bigbank.ui.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bigbank.data.database.entities.Transaction
import com.example.bigbank.utils.formatMoney
import com.example.bigbank.utils.throttledClick
import com.example.bigbank.utils.throttledClickable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onTransactionClick: (Transaction) -> Unit
) {
    val transactions by viewModel.transactions.collectAsState()
    val sortType by viewModel.sortType.collectAsState()

    val backClick = throttledClick { onBack() }
    val sortClick = throttledClick { viewModel.toggleSort() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("История операций") },
                navigationIcon = {
                    TextButton(onClick = backClick) { Text("Назад") }
                },
                actions = {
                    TextButton(onClick = sortClick) {
                        Text(
                            text = if (sortType == SortType.BY_DATE) "По дате" else "По сумме",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Нет операций", color = MaterialTheme.colorScheme.outline)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                items(transactions) { transaction ->
                    TransactionItem(
                        transaction = transaction,
                        onClick = { onTransactionClick(transaction) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun TransactionItem(transaction: Transaction, onClick: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    val dateString = dateFormat.format(Date(transaction.date))
    val amountColor = if (transaction.amount < 0) {
        MaterialTheme.colorScheme.error
    } else {
        Color(0xFF2E7D32)
    }

    ListItem(
        headlineContent = {
            Text(transaction.counterparty, fontWeight = FontWeight.Medium)
        },
        supportingContent = {
            Text(
                "${transaction.category} • $dateString",
                style = MaterialTheme.typography.bodySmall
            )
        },
        trailingContent = {
            Text(
                text = formatMoney(transaction.amount),
                color = amountColor,
                fontWeight = FontWeight.Bold
            )
        },
        modifier = Modifier.throttledClickable { onClick() }
    )
}