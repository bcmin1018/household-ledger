package com.householdledger.core

import java.time.Instant

data class Category(val major: String, val minor: String)

data class Payment(
    val id: String,
    val paidAt: Instant,
    val merchant: String,
    val amount: Long,
    val cardName: String,
    val category: Category? = null,
    /** 공유해서 목록에서 정리한 결제입니다. 지우지 않아야 같은 알림이 다시 저장되지 않습니다. */
    val submitted: Boolean = false,
) {
    val canExport: Boolean get() = category != null && !submitted
}
