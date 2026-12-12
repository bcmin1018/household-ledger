package com.householdledger.adapter

import com.householdledger.core.AppNotification
import com.householdledger.core.Payment
import com.householdledger.core.PaymentSource
import java.security.MessageDigest

/**
 * 토스 부부통장 카드의 결제 알림을 해석합니다.
 *
 * 제목: "19,000원 결제"
 * 본문: "부부통장 카드 | ○○마트 잔액 500,000원"
 *
 * 잔액은 저장하지 않습니다.
 */
class TossPaymentSource(
    private val packageNames: Set<String> = setOf(PACKAGE),
) : PaymentSource {

    override fun parse(notification: AppNotification): Payment? {
        if (notification.packageName !in packageNames) return null

        val title = TITLE.matchEntire(notification.title.trim()) ?: return null
        val text = TEXT.matchEntire(notification.text.trim()) ?: return null
        val amount = title.groupValues[1].replace(",", "").toLongOrNull() ?: return null
        val merchant = text.groupValues[1]

        return Payment(
            id = idOf(notification.postedAt.toEpochMilli(), merchant, amount),
            paidAt = notification.postedAt,
            merchant = merchant,
            amount = amount,
            cardName = CARD_NAME,
        )
    }

    /** 같은 알림은 항상 같은 id가 되어 중복 저장과 중복 제출을 막습니다. */
    private fun idOf(postedAt: Long, merchant: String, amount: Long): String =
        MessageDigest.getInstance("SHA-256")
            .digest("toss|$postedAt|$merchant|$amount".toByteArray())
            .take(12)
            .joinToString("") { "%02x".format(it) }

    companion object {
        const val PACKAGE = "viva.republica.toss"
        private const val CARD_NAME = "토스 부부통장 카드"
        private val TITLE = Regex("""(\d[\d,]*)\s*원\s*결제""")
        private val TEXT = Regex("""부부\s*통장\s*카드\s*\|\s*(.+?)(?:\s+잔액\s*[\d,]+\s*원)?""")
    }
}
