package com.example.bigbank.utils

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

/**
 * Модификатор, который игнорирует повторные клики в течение [throttleTime] миллисекунд.
 * Идеально подходит для кнопок навигации и действий, чтобы избежать дублирования.
 */
fun Modifier.throttledClickable(
    enabled: Boolean = true,
    throttleTime: Long = 500L,
    onClick: () -> Unit
) = composed {
    var lastClickTime by remember { mutableStateOf(0L) }

    this.clickable(
        enabled = enabled,
        interactionSource = remember { MutableInteractionSource() },
        indication = null // Убираем стандартный ripple-эффект, если нужно (по желанию)
    ) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime >= throttleTime) {
            lastClickTime = currentTime
            onClick()
        }
    }
}

/**
 * Возвращает лямбду-колбэк, которая защищена от повторных вызовов.
 * Идеально подходит для параметра onClick в Button, IconButton и TextButton.
 */
@Composable
fun throttledClick(throttleTime: Long = 500L, onClick: () -> Unit): () -> Unit {
    var lastClickTime by remember { mutableStateOf(0L) }
    return {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime >= throttleTime) {
            lastClickTime = currentTime
            onClick()
        }
    }
}
