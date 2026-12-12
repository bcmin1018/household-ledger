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
    val submitted: Boolean = false,
) {
    val canSubmit: Boolean get() = category != null && !submitted
}
