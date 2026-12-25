package com.example.bigbank.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.bigbank.utils.AccountNumberGenerator
import com.example.bigbank.utils.formatMoney
import com.example.bigbank.utils.throttledClick
import com.example.bigbank.utils.throttledClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToTransfer: () -> Unit,
    onNavigateToPayment: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToBudget: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToDeposit: () -> Unit,
    onNavigateToLoan: () -> Unit,
    onNavigateToQr: () -> Unit,
    onNavigateToNotifications: () -> Unit
) {
    val user by viewModel.user.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val totalBalance by viewModel.totalBalance.collectAsState()
    val transactions by viewModel.recentTransactions.collectAsState()
    val totalLoanDebt by viewModel.totalLoanDebt.collectAsState()
    val topUpState by viewModel.topUpState.collectAsState()

    var showTopUpDialog by remember { mutableStateOf(false) }
    var topUpAmount by remember { mutableStateOf("") }

    val mainAccount = accounts.firstOrNull { it.isDefault } ?: accounts.firstOrNull()
    val accountCode = mainAccount?.let {
        it.accountNumber.ifBlank { AccountNumberGenerator.fallbackForId(it.id) }
    } ?: "—"

    val transferClick = throttledClick { onNavigateToTransfer() }
    val paymentClick = throttledClick { onNavigateToPayment() }
    val budgetClick = throttledClick { onNavigateToBudget() }
    val analyticsClick = throttledClick { onNavigateToAnalytics() }
    val depositClick = throttledClick { onNavigateToDeposit() }
    val loanClick = throttledClick { onNavigateToLoan() }
    val qrClick = throttledClick { onNavigateToQr() }
    val notificationsClick = throttledClick { onNavigateToNotifications() }
    val settingsClick = throttledClick { onNavigateToSettings() }
    val topUpOpenClick = throttledClick {
        topUpAmount = ""
        viewModel.resetTopUpState()
        showTopUpDialog = true
    }

    LaunchedEffect(topUpState.isSuccess) {
        if (topUpState.isSuccess) {
            showTopUpDialog = false
            topUpAmount = ""
            viewModel.resetTopUpState()
        }
    }

    // Диалог пополнения
    if (showTopUpDialog) {
        val topUpValue = topUpAmount.toDoubleOrNull()
        val localTopUpError = when {
            topUpAmount.isBlank() -> null
            topUpValue == null -> "Введите корректную сумму"
            topUpValue <= 0.0 -> "Сумма должна быть больше нуля"
            topUpValue > 100_000_000.0 -> "Максимальная сумма пополнения 100 000 000 ₽"
            else -> null
        }
        val isTopUpValid = localTopUpError == null && topUpAmount.isNotBlank()

        AlertDialog(
            onDismissRequest = {
                if (!topUpState.isLoading) {
                    showTopUpDialog = false
                    viewModel.resetTopUpState()
                }
            },
            title = { Text("Пополнение счета") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = topUpAmount,
                        onValueChange = { input ->
                            val normalized = input.replace(',', '.')
                            if (normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) {
                                topUpAmount = normalized
                                if (topUpState.error != null) viewModel.resetTopUpState()
                            }
                        },
                        label = { Text("Сумма (₽)") },
                        placeholder = { Text("Например: 5000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = topUpState.error != null || localTopUpError != null,
                        supportingText = {
                            val errorText = topUpState.error ?: localTopUpError
                            if (errorText != null) {
                                Text(errorText, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("500", "1000", "5000").forEach { preset ->
                            OutlinedButton(
                                onClick = {
                                    topUpAmount = preset
                                    if (topUpState.error != null) viewModel.resetTopUpState()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text("$preset ₽", maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val confirmClick = throttledClick {
                    viewModel.topUp(topUpAmount)
                }
                Button(
                    onClick = confirmClick,
                    enabled = !topUpState.isLoading && isTopUpValid
                ) {
                    if (topUpState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Пополнить")
                    }
                }
            },
            dismissButton = {
                val dismissClick = throttledClick {
                    if (!topUpState.isLoading) {
                        showTopUpDialog = false
                        viewModel.resetTopUpState()
                    }
                }
                TextButton(onClick = dismissClick) {
                    Text("Отмена")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("BigBank") },
                actions = {
                    TextButton(onClick = settingsClick) {
                        Text("Настройки")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Привет, ${user?.name ?: "Пользователь"}!",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            // Карточка баланса
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Общий баланс", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = formatMoney(totalBalance),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Код счета: ${AccountNumberGenerator.format(accountCode)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = topUpOpenClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Пополнить",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Карточка долга
            if (totalLoanDebt > 0L) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Общий долг по кредитам",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = formatMoney(totalLoanDebt),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Быстрые действия
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = transferClick,
                        modifier = Modifier.weight(1f)
                    ) { Text("Перевод", maxLines = 1) }

                    Button(
                        onClick = paymentClick,
                        modifier = Modifier.weight(1f)
                    ) { Text("Оплата", maxLines = 1) }

                    Button(
                        onClick = qrClick,
                        modifier = Modifier.weight(1f)
                    ) { Text("QR-код", maxLines = 1) }
                }
            }

            item {
                OutlinedButton(
                    onClick = budgetClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Мои бюджеты и лимиты")
                }
            }

            item {
                OutlinedButton(
                    onClick = analyticsClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Аналитика расходов")
                }
            }

            item {
                OutlinedButton(
                    onClick = depositClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Мои вклады")
                }
            }

            item {
                OutlinedButton(
                    onClick = loanClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Кредиты")
                }
            }

            item {
                OutlinedButton(
                    onClick = notificationsClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Уведомления")
                }
            }

            // Последние операции
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .throttledClickable { onNavigateToHistory() }
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Последние операции", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Смотреть все >",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (transactions.isEmpty()) {
                item {
                    Text(
                        "Операций пока нет",
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(transactions) { transaction ->
                    ListItem(
                        headlineContent = { Text(transaction.counterparty) },
                        supportingContent = { Text(transaction.category) },
                        trailingContent = {
                            Text(
                                text = formatMoney(transaction.amount),
                                color = if (transaction.amount < 0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    )
                    HorizontalDivider()
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}