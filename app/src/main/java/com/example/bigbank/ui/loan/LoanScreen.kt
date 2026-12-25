package com.example.bigbank.ui.loan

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
import com.example.bigbank.data.database.entities.Loan
import com.example.bigbank.utils.AccountNumberGenerator
import com.example.bigbank.utils.formatMoney
import com.example.bigbank.utils.throttledClick
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanScreen(
    viewModel: LoanViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val loans by viewModel.loans.collectAsState()

    val defaultAccount = accounts.firstOrNull { it.isDefault } ?: accounts.firstOrNull()
    val currentBalance = defaultAccount?.balance ?: 0L

    val accountCode = defaultAccount?.let {
        it.accountNumber.ifBlank { AccountNumberGenerator.fallbackForId(it.id) }
    } ?: "—"

    val focusManager = LocalFocusManager.current

    var amount by remember { mutableStateOf("") }
    var termMonths by remember { mutableStateOf("12") }

    val rate = 19.9

    val backClick = throttledClick { onBack() }
    val issueClick = throttledClick {
        focusManager.clearFocus()
        defaultAccount?.let {
            viewModel.issueLoan(it.id, amount, termMonths.toIntOrNull() ?: 12, rate)
            amount = ""
        }
    }

    val amountDouble = amount.toDoubleOrNull()
    val amountInCents = if (amountDouble != null) (amountDouble * 100).toLong() else 0L
    val termInt = termMonths.toIntOrNull()

    val expectedMonthlyPayment = if (amountInCents > 0 && termInt != null && termInt > 0) {
        calculateMonthlyPaymentPreview(amountInCents, rate, termInt)
    } else {
        0L
    }

    val totalRepay = expectedMonthlyPayment * (termInt ?: 0)
    val overpay = totalRepay - amountInCents

    val totalDebt = loans.sumOf { it.remainingDebt }
    val totalMonthly = loans.sumOf { loan ->
        val monthlyRate = loan.interestRate / 100.0 / 12.0
        val interestPart = (loan.remainingDebt * monthlyRate).roundToLong()
        val isLast = loan.paidMonths + 1 >= loan.termMonths
        if (isLast) loan.remainingDebt + interestPart else loan.monthlyPayment
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Кредиты") },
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
                    Text("Оформить кредит", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "Счет зачисления: ${AccountNumberGenerator.format(accountCode)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Доступно на счете: ${formatMoney(currentBalance)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Сумма (₽)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = termMonths,
                        onValueChange = { termMonths = it },
                        label = { Text("Срок (мес.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Ставка: $rate% годовых", color = MaterialTheme.colorScheme.primary)

                    if (expectedMonthlyPayment > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ежемесячный платеж: ${formatMoney(expectedMonthlyPayment)}",
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                        if (termInt != null && termInt > 0) {
                            Text(
                                text = "Всего к возврату: ${formatMoney(totalRepay)} (переплата ${formatMoney(overpay)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (state.error != null) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    }

                    Button(
                        onClick = issueClick,
                        modifier = Modifier.align(Alignment.End),
                        enabled = amount.isNotBlank() && expectedMonthlyPayment > 0 &&
                                !state.isLoading && defaultAccount != null
                    ) {
                        Text("Взять кредит")
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    if (loans.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Общий долг", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    formatMoney(totalDebt),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Платежи в месяц: ${formatMoney(totalMonthly)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    Text("Мои кредиты", style = MaterialTheme.typography.titleMedium)
                    if (loans.isEmpty()) {
                        Text(
                            "У вас пока нет кредитов",
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            items(loans) { loan ->
                LoanCard(
                    loan = loan,
                    isRepaying = state.isLoading,
                    onRepay = {
                        defaultAccount?.let { viewModel.repayLoan(loan, it.id) }
                    }
                )
            }
        }
    }
}

@Composable
private fun LoanCard(
    loan: Loan,
    isRepaying: Boolean,
    onRepay: () -> Unit
) {
    val monthlyRate = loan.interestRate / 100.0 / 12.0
    val interestPart = (loan.remainingDebt * monthlyRate).roundToLong()
    val isLastPayment = loan.paidMonths + 1 >= loan.termMonths

    val basePayment = if (isLastPayment) {
        loan.remainingDebt + interestPart
    } else {
        loan.monthlyPayment
    }

    val calendar = Calendar.getInstance()
    calendar.timeInMillis = loan.startDate
    calendar.add(Calendar.MONTH, loan.paidMonths + 1)
    val nextPaymentDate = calendar.timeInMillis
    val isEarly = System.currentTimeMillis() < nextPaymentDate

    val overdueDays = if (isEarly) {
        0
    } else {
        ((System.currentTimeMillis() - nextPaymentDate) / (1000L * 60 * 60 * 24)).toInt()
    }

    // 0.1% в день от суммы платежа
    val penalty = if (overdueDays > 0) {
        (basePayment * 0.001 * overdueDays).roundToLong()
    } else {
        0L
    }

    val totalToPay = basePayment + penalty

    val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    val nextDateString = dateFormat.format(Date(nextPaymentDate))

    val repayClick = throttledClick { onRepay() }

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
                Text("Кредит на ${loan.termMonths} мес.", fontWeight = FontWeight.Bold)
                Text(
                    formatMoney(loan.remainingDebt),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text("Ставка: ${loan.interestRate}%", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Ежемесячный платеж: ${formatMoney(loan.monthlyPayment)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Остаток основного долга: ${formatMoney(loan.remainingDebt)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Проценты в следующем платеже: ${formatMoney(interestPart)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Следующий платеж: $nextDateString" +
                        if (isEarly) " (можно оплатить досрочно)" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )

            if (overdueDays > 0) {
                Text(
                    text = "Просрочено на $overdueDays дн.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Пеня: ${formatMoney(penalty)}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                "К оплате: ${formatMoney(totalToPay)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = repayClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isRepaying
            ) {
                Text(
                    when {
                        isRepaying -> "Обработка..."
                        isLastPayment -> if (overdueDays > 0) {
                            "Погасить полностью с пеней"
                        } else {
                            "Погасить полностью"
                        }
                        isEarly -> "Оплатить досрочно"
                        overdueDays > 0 -> "Оплатить с пеней"
                        else -> "Оплатить платеж"
                    }
                )
            }
        }
    }
}

private fun calculateMonthlyPaymentPreview(
    amountInCents: Long,
    rate: Double,
    termMonths: Int
): Long {
    val monthlyRate = rate / 100.0 / 12.0
    if (monthlyRate == 0.0) {
        return (amountInCents / termMonths.toDouble()).roundToLong()
    }
    val factor = (1.0 + monthlyRate).pow(termMonths.toDouble())
    return (amountInCents * monthlyRate * factor / (factor - 1.0)).roundToLong()
}