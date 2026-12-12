package com.householdledger.core

import java.time.Instant

/** 폰에 뜬 알림 중 결제 해석에 필요한 내용만 담습니다. */
data class AppNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val postedAt: Instant,
)

/** 결제수단 하나. 새 결제수단은 이 인터페이스를 구현해 추가합니다. */
interface PaymentSource {
    /** 이 결제수단의 결제 알림이 아니면 null을 돌려줍니다. */
    fun parse(notification: AppNotification): Payment?
}

/** 내 폰에 있는 결제 내역. */
interface PaymentStore {
    /** 같은 id가 이미 있으면 저장하지 않고 false를 돌려줍니다. */
    fun addIfAbsent(payment: Payment): Boolean
    fun update(payment: Payment)
    fun find(id: String): Payment?
    fun findUnsubmitted(): List<Payment>
}
