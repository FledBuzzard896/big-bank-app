package com.example.bigbank.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.NumberFormat
import java.util.Locale

fun formatMoney(amountInCents: Long): String {
    val format = NumberFormat.getCurrencyInstance(Locale("ru", "RU"))
    return format.format(amountInCents / 100.0)
}

// Маска для телефона: +7 (999) 123-45-67
class PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        // Ограничиваем ввод 10 цифрами (без учета +7)
        val trimmed = if (text.text.length >= 10) text.text.substring(0, 10) else text.text
        var out = "+7 "

        if (trimmed.isNotEmpty()) {
            out += "("
            for (i in trimmed.indices) {
                if (i == 3) out += ") "
                if (i == 6 || i == 8) out += "-"
                out += trimmed[i]
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 3 // После "+7 "
                if (offset <= 3) return offset + 4 // Внутри скобок
                if (offset <= 6) return offset + 6 // После скобок
                if (offset <= 8) return offset + 7 // После первого дефиса
                if (offset <= 10) return offset + 8 // После второго дефиса
                return 18
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 3) return 0
                if (offset <= 7) return offset - 4
                if (offset <= 11) return offset - 6
                if (offset <= 14) return offset - 7
                if (offset <= 17) return offset - 8
                return 10
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

// Маска для карты: 0000 0000 0000 0000
class CardVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        // Ограничиваем ввод 16 цифрами
        val trimmed = if (text.text.length >= 16) text.text.substring(0, 16) else text.text
        val formatted = trimmed.chunked(4).joinToString(" ")

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset == 0) return 0
                // Высчитываем позицию с учетом добавленных пробелов
                return (offset + (offset - 1) / 4).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset == 0) return 0
                var originalOffset = 0
                for (i in 0 until offset.coerceAtMost(formatted.length)) {
                    if (formatted[i] != ' ') originalOffset++
                }
                return originalOffset.coerceIn(0, trimmed.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}