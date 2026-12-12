package com.householdledger.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.householdledger.LedgerApplication
import com.householdledger.core.Category
import com.householdledger.core.Payment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

data class InboxState(
    val payments: List<Payment> = emptyList(),
    val submitting: Boolean = false,
    val message: String? = null,
) {
    val readyCount: Int get() = payments.count { it.canSubmit }
}

class InboxViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LedgerApplication
    private val service = app.paymentService
    private val _state = MutableStateFlow(InboxState())
    val state: StateFlow<InboxState> = _state.asStateFlow()

    init {
        viewModelScope.launch { app.paymentsChanged.collect { reload() } }
    }

    fun refresh() {
        viewModelScope.launch { reload() }
    }

    fun classify(payment: Payment, category: Category) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { service.classify(payment.id, category) }
            reload()
        }
    }

    fun submit() {
        if (_state.value.submitting) return
        _state.update { it.copy(submitting = true) }
        viewModelScope.launch {
            val message = try {
                val count = withContext(Dispatchers.IO) { service.submit() }
                "${count}건을 가계부에 올렸습니다"
            } catch (e: IOException) {
                e.message ?: "전송하지 못했습니다"
            }
            reload()
            _state.update { it.copy(submitting = false, message = message) }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private suspend fun reload() {
        val payments = withContext(Dispatchers.IO) { service.list() }
        _state.update { it.copy(payments = payments) }
    }
}
