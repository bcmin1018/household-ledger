package com.householdledger.core

class PaymentService(
    private val sources: List<PaymentSource>,
    private val store: PaymentStore,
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

    /** 내보낼 결제. 분류를 정한 것만, 결제한 순서대로 돌려줍니다. */
    fun listReadyToExport(): List<Payment> =
        store.findUnsubmitted().filter { it.canExport }.sortedBy { it.paidAt }

    /** 공유를 마친 결제를 목록에서 정리합니다. */
    fun markSubmitted(ids: Collection<String>) {
        ids.mapNotNull(store::find)
            .filter { it.canExport }
            .forEach { store.update(it.copy(submitted = true)) }
    }
}
