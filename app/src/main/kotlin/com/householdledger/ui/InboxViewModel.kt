package com.householdledger.ui

import android.app.Application
import android.net.Uri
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

/** CSV로 내보낸 결제. shareFile은 공유 창을 아직 열지 않았을 때만 있습니다. */
data class Export(val paymentIds: List<String>, val shareFile: Uri? = null)

data class InboxState(
    val payments: List<Payment> = emptyList(),
    val exporting: Boolean = false,
    val export: Export? = null,
    val message: String? = null,
) {
    val readyCount: Int get() = payments.count { it.canExport }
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

    /** 공유할 CSV를 만듭니다. 공유 창은 화면이 state.export를 보고 엽니다. */
    fun share() = export { payments -> Export(payments.map { it.id }, shareFile = app.paymentExporter.createShareFile(payments)) }

    fun newFileName(): String = app.paymentExporter.fileName()

    /** 사용자가 고른 위치에 CSV를 저장합니다. */
    fun saveTo(target: Uri) = export { payments ->
        app.paymentExporter.save(payments, target)
        Export(payments.map { it.id })
    }

    private fun export(write: (List<Payment>) -> Export) {
        if (_state.value.exporting) return
        _state.update { it.copy(exporting = true) }
        viewModelScope.launch {
            try {
                val export = withContext(Dispatchers.IO) {
                    service.listReadyToExport().takeIf { it.isNotEmpty() }?.let(write)
                }
                _state.update { it.copy(export = export) }
            } catch (e: IOException) {
                _state.update { it.copy(message = "파일을 만들지 못했습니다") }
            } finally {
                _state.update { it.copy(exporting = false) }
            }
        }
    }

    fun shareOpened() = _state.update { it.copy(export = it.export?.copy(shareFile = null)) }

    /** 잘 내보냈다고 사용자가 확인했을 때만 목록에서 정리합니다. */
    fun finishExport(clear: Boolean) {
        val export = _state.value.export ?: return
        _state.update { it.copy(export = null) }
        if (!clear) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { service.markSubmitted(export.paymentIds) }
            reload()
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private suspend fun reload() {
        val payments = withContext(Dispatchers.IO) { service.list() }
        _state.update { it.copy(payments = payments) }
    }
}
