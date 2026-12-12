package com.householdledger.core

class PaymentService(
    private val sources: List<PaymentSource>,
    private val store: PaymentStore,
    private val ledger: SharedLedger,
) {
    /** 결제 알림이면 저장합니다. 새로 저장했을 때만 true입니다. */
    fun collect(notification: AppNotification): Boolean {
        val payment = sources.firstNotNullOfOrNull { it.parse(notification) } ?: return false
        return store.addIfAbsent(payment)
    }

    fun list(): List<Payment> = store.findUnsubmitted().sortedByDescending { it.paidAt }

    fun classify(id: String, category: Category) {
        val payment = store.find(id) ?: return
        if (payment.submitted) return
        store.update(payment.copy(category = category))
    }

    /** 분류한 결제만 공유 가계부에 올리고, 올린 건수를 돌려줍니다. */
    fun submit(): Int {
        val ready = store.findUnsubmitted().filter { it.canSubmit }
        if (ready.isEmpty()) return 0
        ledger.append(ready)
        ready.forEach { store.update(it.copy(submitted = true)) }
        return ready.size
    }
}
