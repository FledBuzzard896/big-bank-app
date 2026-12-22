package com.example.bigbank.ui.payment

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.bigbank.data.ServiceProvider
import com.example.bigbank.data.ServicesList
import com.example.bigbank.ui.qr.QrCodeDialog
import com.example.bigbank.ui.qr.QrScannerDialog
import com.example.bigbank.utils.QrPayloadCodec
import com.example.bigbank.utils.QrPaymentPayload
import com.example.bigbank.utils.formatMoney
import com.example.bigbank.utils.throttledClick
import com.example.bigbank.utils.throttledClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    viewModel: PaymentViewModel,
    onBack: () -> Unit,
    openQr: Boolean = false
) {
    val state by viewModel.state.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val templates by viewModel.templates.collectAsState()

    var selectedService by remember { mutableStateOf<ServiceProvider?>(null) }
    var amount by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var saveTemplate by remember { mutableStateOf(false) }

    var showScanner by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var qrPayload by remember { mutableStateOf<String?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }

    var qrAutoOpened by rememberSaveable { mutableStateOf(false) }

    val defaultAccount = accounts.firstOrNull()
    val focusManager = LocalFocusManager.current

    // Автозапуск сканера при переходе с дашборда
    LaunchedEffect(openQr) {
        if (openQr && !qrAutoOpened && selectedService == null) {
            showScanner = true
            qrAutoOpened = true
        }
    }

    val isRetailPurchase = selectedService?.category in listOf("Продукты", "Транспорт", "Развлечения")

    val detailsLabel = when (selectedService?.name) {
        "ЖКХ (Квартплата)", "Электроэнергия" -> "Лицевой счет квартиры"
        "Транспортный налог" -> "ИНН или номер квитанции"
        "Штраф ГИБДД" -> "Номер постановления (УИН)"
        "Мобильная связь" -> "Номер телефона"
        "Пятерочка", "Перекресток", "Магнит", "ВкусВилл" -> "Номер карты лояльности (необязательно)"
        "Яндекс Такси" -> "Комментарий к поездке (необязательно)"
        "Метро" -> "Номер карты Тройка (необязательно)"
        "КиноПарк" -> "Номер брони (необязательно)"
        "Вкусно и точка" -> "Номер столика (необязательно)"
        else -> "Реквизиты платежа"
    }

    val detailsPlaceholder = when (selectedService?.name) {
        "Штраф ГИБДД" -> "Например: 18810177230012345678"
        "Мобильная связь" -> "Например: +7 (999) 123-45-67"
        "Пятерочка", "Перекресток", "Магнит", "ВкусВилл" -> "Например: 1234567890"
        "Яндекс Такси" -> "Например: Домой"
        "Метро" -> "Например: 1234567890"
        "КиноПарк" -> "Например: 12345"
        "Вкусно и точка" -> "Например: 12"
        else -> "Например: 1234567890"
    }

    val backClick = throttledClick {
        if (selectedService != null) {
            selectedService = null
            amount = ""
            details = ""
            saveTemplate = false
        } else {
            onBack()
        }
    }

    val payClick = throttledClick {
        focusManager.clearFocus()
        defaultAccount?.let {
            val finalDetails = if (details.isBlank() && isRetailPurchase) "Без чека" else details

            viewModel.pay(
                it.id,
                selectedService!!.name,
                selectedService!!.category,
                finalDetails,
                amount,
                saveTemplate
            )
        }
    }

    val scanClick = throttledClick { showScanner = true }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (selectedService == null) "Оплата услуг"
                        else "Оплата: ${selectedService!!.name}"
                    )
                },
                navigationIcon = {
                    TextButton(onClick = backClick) { Text("Назад") }
                }
            )
        }
    ) { padding ->
        if (selectedService == null) {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                Button(
                    onClick = scanClick,
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Text("Сканировать QR для оплаты")
                }

                if (scanError != null) {
                    Text(
                        text = scanError!!,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                Text(
                    "Мои шаблоны",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )

                if (templates.isEmpty()) {
                    Text(
                        "Нет сохраненных шаблонов",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline
                    )
                } else {
                    LazyRow(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(templates) { template ->
                            Card(modifier = Modifier.width(180.dp)) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .throttledClickable {
                                                val service = ServicesList.providers.find { it.name == template.serviceName }
                                                if (service != null) {
                                                    selectedService = service
                                                    details = template.accountDetails
                                                }
                                            }
                                    ) {
                                        Text(
                                            text = template.serviceName,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = template.accountDetails,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1
                                        )
                                    }

                                    val deleteClick = throttledClick { viewModel.deleteTemplate(template) }
                                    IconButton(onClick = deleteClick, modifier = Modifier.size(24.dp)) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Удалить шаблон",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Text(
                    "Все услуги",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )

                val groupedProviders = ServicesList.providers.groupBy { it.category }

                LazyColumn {
                    groupedProviders.forEach { (category, providers) ->
                        item {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                            )
                        }
                        items(providers) { provider ->
                            ListItem(
                                headlineContent = { Text(provider.name) },
                                modifier = Modifier.throttledClickable { selectedService = provider }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        } else {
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
                Text(
                    "Счет списания: ${formatMoney(defaultAccount?.balance ?: 0)}",
                    style = MaterialTheme.typography.bodyLarge
                )

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(detailsLabel) },
                    placeholder = { Text(detailsPlaceholder) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Сумма (₽)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Button(
                    onClick = throttledClick {
                        val service = selectedService ?: return@throttledClick
                        val payload = QrPaymentPayload(
                            serviceName = service.name,
                            details = details,
                            amount = amount
                        )
                        qrPayload = QrPayloadCodec.encode(payload)
                        showQrDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = amount.isNotBlank() && details.isNotBlank()
                ) {
                    Text("Сгенерировать QR для оплаты")
                }

                if (!isRetailPurchase) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveTemplate, onCheckedChange = { saveTemplate = it })
                        Text("Сохранить как шаблон")
                    }
                }

                if (state.error != null) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                } else {
                    Button(
                        onClick = payClick,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = amount.isNotBlank() &&
                                (details.isNotBlank() || isRetailPurchase) &&
                                !state.isLoading
                    ) {
                        Text("Оплатить")
                    }
                }
            }
        }
    }

    if (showScanner) {
        QrScannerDialog(
            onDismiss = { showScanner = false },
            onScanned = { raw ->
                showScanner = false
                val payload = QrPayloadCodec.decode(raw)

                if (payload == null) {
                    scanError = "Неверный формат QR"
                } else {
                    val service = ServicesList.providers.find { it.name == payload.serviceName }

                    if (service == null) {
                        scanError = "Услуга не найдена: ${payload.serviceName}"
                    } else {
                        selectedService = service
                        details = payload.details
                        amount = payload.amount
                        scanError = null
                    }
                }
            }
        )
    }

    if (showQrDialog && qrPayload != null) {
        QrCodeDialog(
            payload = qrPayload!!,
            onDismiss = { showQrDialog = false }
        )
    }
}