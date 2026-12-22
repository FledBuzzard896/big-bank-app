package com.example.bigbank.utils

import kotlin.random.Random

object AccountNumberGenerator {
    fun generate(): String {
        val suffix = Random.nextLong(100_000_000_000L, 1_000_000_000_000L)
        return "2200" + suffix.toString().padStart(12, '0')
    }

    fun format(cardNumber: String): String {
        val digits = cardNumber.filter { it.isDigit() }
        if (digits.length != 16) return cardNumber
        return digits.chunked(4).joinToString(" ")
    }

    fun fallbackForId(id: Long): String {
        val digits = id.toString().takeLast(12).padStart(12, '0')
        return "2200$digits"
    }
}