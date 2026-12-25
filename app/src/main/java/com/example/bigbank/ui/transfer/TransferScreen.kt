package com.example.bigbank.ui.transfer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.bigbank.utils.CardVisualTransformation
import com.example.bigbank.utils.PhoneVisualTransformation
import com.example.bigbank.utils.throttledClick

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferScreen(
    viewModel: TransferViewModel,
    onBack: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val state by viewModel.state.collectAsState()

    var recipient by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedFromAccount by remember { mutableStateOf<Long?>(null) }

    // 0 — телефон, 1 — карта
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    val focusManager = LocalFocusManager.current

    LaunchedEffect(accounts) {
        if (accounts.isNotEmpty() && selectedFromAccount == null) {
            selectedFromAccount = accounts.first().id
        }
    }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) onBack()
    }

    val backClick = throttledClick { onBack() }
    val transferClick = throttledClick {
        focusManager.clearFocus()
        if (selectedFromAccount != null && recipient.isNotBlank()) {
            val finalRecipient = if (selectedTabIndex == 0) "+7$recipient" else recipient
            viewModel.transfer(selectedFromAccount!!, finalRecipient, amount)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Перевод средств") },
                navigationIcon = {
                    TextButton(onClick = backClick) { Text("Назад") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Вкладки: телефон / карта
            TabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = {
                        selectedTabIndex = 0
                        recipient = ""
                    },
                    text = { Text("По телефону") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = {
                        selectedTabIndex = 1
                        recipient = ""
                    },
                    text = { Text("По карте") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTabIndex == 0) {
                Text("Номер телефона", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        val normalized = when {
                            digits.length == 11 && (digits.startsWith("7") || digits.startsWith("8")) -> {
                                digits.drop(1)
                            }
                            digits.length > 10 -> digits.takeLast(10)
                            else -> digits
                        }
                        if (normalized.length <= 10) {
                            recipient = normalized
                        }
                    },
                    visualTransformation = PhoneVisualTransformation(),
                    placeholder = { Text("+7 (999) 000-00-00") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
            } else {
                Text("Номер карты", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 16) {
                            recipient = digits
                        }
                    },
                    visualTransformation = CardVisualTransformation(),
                    placeholder = { Text("0000 0000 0000 0000") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }

            Text("Сумма (₽)", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                Button(
                    onClick = transferClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = amount.isNotBlank() && recipient.isNotBlank()
                ) {
                    Text("Перевести")
                }
            }
        }
    }
}