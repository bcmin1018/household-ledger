package com.householdledger.adapter

import com.householdledger.core.AppNotification
import com.householdledger.core.Payment
import com.householdledger.core.PaymentSource
import java.security.MessageDigest

/**
 * 토스 부부통장 카드의 결제 알림을 해석합니다.
 *
 * 토스는 상황에 따라 문구의 순서를 바꿉니다. 그래서 정해진 형식과 맞추지 않고,
 * 제목과 본문 어디든 "부부통장 카드"와 "○○원 결제"가 있으면 결제로 봅니다.
 *
 * - "19,000원 결제" / "부부통장 카드 | ○○마트 잔액 500,000원"
 * - "500원 캐시백" / "19,000원 결제 | ○○마트 잔액 500,000원(부부통장 카드)"
 *
 * 금액은 캐시백을 빼지 않은 결제 금액이고, 잔액은 저장하지 않습니다.
 */
class TossPaymentSource(
    private val packageNames: Set<String> = setOf(PACKAGE),
) : PaymentSource {

    override fun parse(notification: AppNotification): Payment? {
        if (notification.packageName !in packageNames) return null

        val content = "${notification.title}\n${notification.text}"
        if (!CARD.containsMatchIn(content) || NOT_PAID.containsMatchIn(content)) return null
        val amount = PAID.find(content)?.groupValues?.get(1)?.replace(",", "")?.toLongOrNull() ?: return null
        val merchant = merchantIn(notification.text)

        return Payment(
            id = idOf(notification.postedAt.toEpochMilli(), merchant, amount),
            paidAt = notification.postedAt,
            merchant = merchant,
            amount = amount,
            cardName = CARD_NAME,
        )
    }

    /** 본문에서 카드 이름, 결제 금액, 잔액을 걷어 내고 처음 남는 말이 가맹점입니다. 없어도 결제는 놓치지 않습니다. */
    private fun merchantIn(text: String): String =
        listOf(CARD, PAID, BALANCE)
            .fold(text) { rest, known -> rest.replace(known, "|") }
            .split("|", "\n")
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?: UNKNOWN_MERCHANT

    /** 같은 알림은 항상 같은 id가 되어 중복 저장을 막습니다. */
    private fun idOf(postedAt: Long, merchant: String, amount: Long): String =
        MessageDigest.getInstance("SHA-256")
            .digest("toss|$postedAt|$merchant|$amount".toByteArray())
            .take(12)
            .joinToString("") { "%02x".format(it) }

    companion object {
        const val PACKAGE = "viva.republica.toss"
        private const val CARD_NAME = "토스 부부통장 카드"
        private const val UNKNOWN_MERCHANT = "가맹점 확인 필요"
        private val CARD = Regex("""\(?\s*부부\s*통장\s*카드\s*\)?""")
        private val PAID = Regex("""(\d[\d,]*)\s*원\s*결제""")
        private val BALANCE = Regex("""잔액\s*[\d,]+\s*원""")

        /** 취소·실패한 결제와 "결제하면 캐시백" 같은 광고는 쓴 돈이 아닙니다. */
        private val NOT_PAID = Regex("""(?:결제|승인)\s*(?:가|이|를|을)?\s*(?:취소|실패|거절|예정|하면|하고|할|시\s)""")
    }
}
