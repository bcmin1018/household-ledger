package com.householdledger.adapter

import com.householdledger.core.AppNotification
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TossPaymentSourceTest {
    private val source = TossPaymentSource()

    @Test
    fun `가맹점과 금액을 읽고 잔액은 버린다`() {
        val payment = assertNotNull(parse("19,000원 결제", "부부통장 카드 | 튼튼부부마트 잔액 500,000원"))
        assertEquals("튼튼부부마트", payment.merchant)
        assertEquals(19_000, payment.amount)
    }

    @Test
    fun `가맹점 이름에 띄어쓰기가 있거나 잔액이 없어도 읽는다`() {
        assertEquals("튼튼 마트 1호점", parse("900원 결제", "부부통장 카드 | 튼튼 마트 1호점 잔액 0원")?.merchant)
        assertEquals("튼튼마트", parse("1,234,000원 결제", "부부통장 카드 | 튼튼마트")?.merchant)
    }

    @Test
    fun `부부통장 카드 결제가 아니면 무시한다`() {
        val text = "부부통장 카드 | 튼튼마트 잔액 500,000원"
        assertNull(parse("19,000원 결제", "내 통장 카드 | 튼튼마트 잔액 500,000원"))
        assertNull(parse("19,000원 결제 취소", text))
        assertNull(parse("19,000원 입금", text))
        assertNull(parse("○○○님", "예상 환급액을 조회할 수 있어요."))
        assertNull(parse("19,000원 결제", text, packageName = "other.app"))
    }

    @Test
    fun `같은 알림은 같은 id, 다른 시각은 다른 id가 된다`() {
        val title = "19,000원 결제"
        val text = "부부통장 카드 | 튼튼마트 잔액 500,000원"
        assertEquals(parse(title, text)?.id, parse(title, text)?.id)
        assertNotEquals(parse(title, text)?.id, parse(title, text, at = 2_000)?.id)
    }

    private fun parse(
        title: String,
        text: String,
        packageName: String = TossPaymentSource.PACKAGE,
        at: Long = 1_000,
    ) = source.parse(AppNotification(packageName, title, text, Instant.ofEpochMilli(at)))
}
