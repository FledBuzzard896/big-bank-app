package com.example.bigbank.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.database.entities.AppNotification
import com.example.bigbank.data.repository.BankRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val repository: BankRepository
) : ViewModel() {

    val notifications: StateFlow<List<AppNotification>> = repository.getNotifications()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val unreadCount: StateFlow<Int> = repository.getUnreadNotificationsCount()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun markRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearNotifications() }
    }
}