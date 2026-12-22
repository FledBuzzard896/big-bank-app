package com.example.bigbank.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bigbank.utils.throttledClick
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val backClick = throttledClick { onBack() }

    // Цвета известных категорий
    val categoryColors = mapOf(
        "Коммунальные услуги" to Color(0xFFE53935),
        "Оплата услуг" to Color(0xFFE53935),
        "Штрафы" to Color(0xFF8E24AA),
        "Продукты" to Color(0xFF4CAF50),
        "Транспорт" to Color(0xFF29B6F6),
        "Развлечения" to Color(0xFFFF9800),
        "Связь" to Color(0xFFFDD835),
        "Налоги" to Color(0xFF795548),
        "Перевод" to Color(0xFF607D8B),
        "Переводы" to Color(0xFF607D8B),
        "Кредит" to Color(0xFF7E57C2),
        "Вклад" to Color(0xFF26A69A)
    )

    // Палитра для неизвестных категорий
    val fallbackColors = listOf(
        Color(0xFF5C6BC0),
        Color(0xFFEF5350),
        Color(0xFF66BB6A),
        Color(0xFFFFA726),
        Color(0xFFAB47BC),
        Color(0xFF26C6DA),
        Color(0xFFD4E157),
        Color(0xFFFF7043)
    )

    fun colorFor(category: String, index: Int): Color {
        return categoryColors[category] ?: fallbackColors[index % fallbackColors.size]
    }

    val currentMonth = SimpleDateFormat("LLLL", Locale("ru", "RU")).format(Date())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Аналитика") },
                navigationIcon = {
                    TextButton(onClick = backClick) { Text("Назад") }
                }
            )
        }
    ) { padding ->
        if (state.data.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("У вас пока нет расходов", color = MaterialTheme.colorScheme.outline)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Расходы за $currentMonth",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = String.format("%,.2f ₽", state.totalExpenses),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Кольцевая диаграмма
                item {
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 40.dp.toPx()
                            val radius = (size.minDimension - strokeWidth) / 2
                            val center = Offset(size.width / 2, size.height / 2)
                            val rect = Size(radius * 2, radius * 2)

                            // Фон кольца
                            drawArc(
                                color = Color.LightGray.copy(alpha = 0.25f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = rect,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )

                            if (state.totalExpenses > 0f) {
                                var currentAngle = -90f
                                val gapAngle = 3f

                                state.data.forEachIndexed { index, item ->
                                    val sweepAngle = item.amount / state.totalExpenses * 360f
                                    val sectorColor = colorFor(item.category, index)

                                    drawArc(
                                        color = sectorColor,
                                        startAngle = currentAngle + gapAngle / 2,
                                        sweepAngle = (sweepAngle - gapAngle).coerceAtLeast(0f),
                                        useCenter = false,
                                        topLeft = Offset(center.x - radius, center.y - radius),
                                        size = rect,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                    )
                                    currentAngle += sweepAngle
                                }
                            }
                        }
                    }
                }

                // Список категорий
                itemsIndexed(state.data) { index, item ->
                    val color = colorFor(item.category, index)
                    val percentage = if (state.totalExpenses > 0f) {
                        (item.amount / state.totalExpenses * 100).roundToInt()
                    } else {
                        0
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(color.copy(alpha = 0.2f), shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.category.take(1).uppercase(),
                                color = color,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${item.operationCount} операций",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = String.format("-%,.2f ₽", abs(item.amount)),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$percentage%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        }
    }
}