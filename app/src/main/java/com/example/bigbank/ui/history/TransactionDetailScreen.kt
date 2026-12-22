package com.example.bigbank.ui.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bigbank.data.database.entities.Transaction
import com.example.bigbank.utils.formatMoney
import com.example.bigbank.utils.throttledClick
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    transaction: Transaction?,
    onBack: () -> Unit
) {
    val backClick = throttledClick { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Детали операции") },
                navigationIcon = {
                    TextButton(onClick = backClick) { Text("Назад") }
                }
            )
        }
    ) { padding ->
        if (transaction == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val isExpense = transaction.amount < 0
        val amountColor = if (isExpense) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
        val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("ru", "RU"))
        val dateString = dateFormat.format(Date(transaction.date))

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Аватар контрагента
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = transaction.counterparty.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = formatMoney(transaction.amount),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )

            Text(
                text = if (transaction.status == "COMPLETED") "Выполнено" else transaction.status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            DetailRow(label = "Получатель / Отправитель", value = transaction.counterparty)
            DetailRow(label = "Категория", value = transaction.category)
            DetailRow(label = "Дата и время", value = dateString)
            DetailRow(label = "Тип операции", value = transaction.type)
            if (!transaction.description.isNullOrBlank()) {
                DetailRow(label = "Описание", value = transaction.description!!)
            }
            DetailRow(label = "ID транзакции", value = transaction.id.toString())
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}