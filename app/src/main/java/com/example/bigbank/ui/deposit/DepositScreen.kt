package com.example.bigbank.ui.deposit

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.bigbank.data.database.entities.Deposit
import com.example.bigbank.utils.formatMoney
import com.example.bigbank.utils.throttledClick
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepositScreen(
    viewModel: DepositViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val deposits by viewModel.deposits.collectAsState()

    val defaultAccount = accounts.firstOrNull()
    val currentBalance = defaultAccount?.balance ?: 0L
    val focusManager = LocalFocusManager.current

    var amount by remember { mutableStateOf("") }
    var termMonths by remember { mutableStateOf("6") }

    // Диалог закрытия
    var showCloseDialog by remember { mutableStateOf(false) }
    var depositToClose by remember { mutableStateOf<Deposit?>(null) }
    var isEarlyCloseAction by remember { mutableStateOf(false) }

    val rate = 20.3

    val backClick = throttledClick { onBack() }
    val openClick = throttledClick {
        focusManager.clearFocus()
        defaultAccount?.let {
            viewModel.openDeposit(it.id, amount, termMonths.toIntOrNull() ?: 6, rate)
            amount = ""
        }
    }

    val amountDouble = amount.toDoubleOrNull()
    val amountInCents = if (amountDouble != null) (amountDouble * 100).toLong() else 0L
    val termInt = termMonths.toIntOrNull()

    val isBalanceExceeded = amountInCents > currentBalance
    val isNonPositive = amountDouble != null && amountDouble <= 0
    val isTermInvalid = termInt == null || termInt <= 0

    val expectedIncome = if (amountDouble != null && amountDouble > 0 && termInt != null && termInt > 0) {
        (amountDouble * 100 * (rate / 100.0) * (termInt / 12.0)).roundToLong()
    } else {
        0L
    }

    if (showCloseDialog && depositToClose != null) {
        val interest = (depositToClose!!.amount * (depositToClose!!.interestRate / 100.0) *
                (depositToClose!!.termMonths / 12.0)).roundToLong()

        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text(if (isEarlyCloseAction) "Досрочное закрытие" else "Закрытие вклада") },
            text = {
                if (isEarlyCloseAction) {
                    Text("Вы уверены, что хотите закрыть вклад? При досрочном закрытии вы потеряете начисленные проценты в размере ${formatMoney(interest)}.")
                } else {
                    Text("Срок вклада истек. Вы получите тело вклада и начисленные проценты. Итого: ${formatMoney(depositToClose!!.amount + interest)}.")
                }
            },
            confirmButton = {
                val confirmClick = throttledClick {
                    defaultAccount?.let {
                        viewModel.closeDeposit(depositToClose!!, it.id, isEarlyCloseAction)
                    }
                    showCloseDialog = false
                }
                TextButton(onClick = confirmClick) {
                    Text(
                        "Подтвердить",
                        color = if (isEarlyCloseAction) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            },
            dismissButton = {
                val dismissClick = throttledClick { showCloseDialog = false }
                TextButton(onClick = dismissClick) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Вклады") },
                navigationIcon = {
                    TextButton(onClick = backClick) { Text("Назад") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
                .imePadding()
                .padding(16.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Открыть вклад", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "Счет списания: ${formatMoney(currentBalance)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { input ->
                            val normalized = input.replace(',', '.')
                            if (normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) {
                                amount = normalized
                            }
                        },
                        label = { Text("Сумма (₽)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = isBalanceExceeded || isNonPositive,
                        supportingText = {
                            when {
                                isBalanceExceeded -> Text(
                                    "Недостаточно средств на счете",
                                    color = MaterialTheme.colorScheme.error
                                )
                                isNonPositive -> Text(
                                    "Сумма должна быть больше нуля",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = termMonths,
                        onValueChange = { input ->
                            if (input.matches(Regex("^\\d{0,3}$"))) {
                                termMonths = input
                            }
                        },
                        label = { Text("Срок (мес.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = termMonths.isNotBlank() && isTermInvalid,
                        supportingText = {
                            if (termMonths.isNotBlank() && isTermInvalid) {
                                Text(
                                    "Срок должен быть больше нуля",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text("Ставка: $rate% годовых", color = MaterialTheme.colorScheme.primary)

                        if (expectedIncome > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Прогнозируемый доход: +${formatMoney(expectedIncome)}",
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (state.error != null) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    }

                    Button(
                        onClick = openClick,
                        modifier = Modifier.align(Alignment.End),
                        enabled = amount.isNotBlank() &&
                                expectedIncome > 0 &&
                                !isBalanceExceeded &&
                                !isNonPositive &&
                                !isTermInvalid &&
                                !state.isLoading
                    ) {
                        Text("Открыть")
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Мои вклады", style = MaterialTheme.typography.titleMedium)
                    if (deposits.isEmpty()) {
                        Text(
                            "У вас пока нет вкладов",
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            items(deposits) { deposit ->
                val expectedInterest = (deposit.amount * (deposit.interestRate / 100.0) *
                        (deposit.termMonths / 12.0)).roundToLong()

                // Дата окончания вклада
                val calendar = Calendar.getInstance()
                calendar.timeInMillis = deposit.startDate
                calendar.add(Calendar.MONTH, deposit.termMonths)
                val endDateMillis = calendar.timeInMillis
                val isMature = System.currentTimeMillis() >= endDateMillis

                val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                val endDateString = dateFormat.format(Date(endDateMillis))

                val closeClick = throttledClick {
                    depositToClose = deposit
                    isEarlyCloseAction = !isMature
                    showCloseDialog = true
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Вклад на ${deposit.termMonths} мес.", fontWeight = FontWeight.Bold)
                            Text(
                                formatMoney(deposit.amount),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Ставка: ${deposit.interestRate}%", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Доход: +${formatMoney(expectedInterest)}",
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Окончание: $endDateString",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = closeClick,
                            modifier = Modifier.fillMaxWidth(),
                            colors = if (isMature) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        ) {
                            Text(if (isMature) "Забрать вклад с процентами" else "Закрыть досрочно")
                        }
                    }
                }
            }
        }
    }
}