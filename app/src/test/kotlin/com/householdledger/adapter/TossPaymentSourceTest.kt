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
    fun `캐시백을 받은 결제는 본문의 결제 금액을 읽는다`() {
        val payment = assertNotNull(parse("500원 캐시백", "34,000원 결제 | 튼튼식당 잔액 500,000원(부부통장 카드)"))
        assertEquals("튼튼식당", payment.merchant)
        assertEquals(34_000, payment.amount)
        assertEquals("튼튼 식당(본점)", parse("1,000원 캐시백", "900원 결제 | 튼튼 식당(본점)(부부통장 카드)")?.merchant)
    }

    @Test
    fun `부부통장 카드 결제가 아닌 캐시백은 무시한다`() {
        assertNull(parse("500원 캐시백", "34,000원 결제 | 튼튼식당 잔액 500,000원(내 통장 카드)"))
        assertNull(parse("500원 캐시백", "34,000원 결제 취소 | 튼튼식당 잔액 500,000원(부부통장 카드)"))
        assertNull(parse("500원 캐시백", "이벤트 캐시백이 들어왔어요."))
    }

    @Test
    fun `처음 보는 문구 순서여도 부부통장 카드 결제면 읽는다`() {
        val payment = assertNotNull(parse("부부통장 카드", "튼튼식당 | 12,000원 결제 | 잔액 500,000원"))
        assertEquals("튼튼식당", payment.merchant)
        assertEquals(12_000, payment.amount)
        assertEquals("튼튼식당", parse("포인트 적립", "튼튼식당 12,000원 결제\n부부통장 카드 잔액 500,000원")?.merchant)
    }

    @Test
    fun `가맹점을 찾지 못해도 결제는 남긴다`() {
        val payment = assertNotNull(parse("12,000원 결제", "부부통장 카드 잔액 500,000원"))
        assertEquals("가맹점 확인 필요", payment.merchant)
        assertEquals(12_000, payment.amount)
    }

    @Test
    fun `취소나 실패, 광고는 무시한다`() {
        assertNull(parse("결제 취소", "12,000원 결제 | 튼튼식당(부부통장 카드)"))
        assertNull(parse("12,000원 결제 실패", "부부통장 카드 | 튼튼식당"))
        assertNull(parse("캐시백 이벤트", "부부통장 카드로 10,000원 결제하면 500원을 드려요"))
        assertNull(parse("500원 캐시백", "부부통장 카드 캐시백이 들어왔어요"))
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
