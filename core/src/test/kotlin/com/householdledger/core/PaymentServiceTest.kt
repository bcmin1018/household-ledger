package com.householdledger.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PaymentServiceTest {
    private val store = FakeStore()
    private val ledger = FakeLedger()
    private val service = PaymentService(listOf(FakeSource), store, ledger)
    private val food = Category("식비", "외식비")

    @Test
    fun `결제 알림만 저장한다`() {
        assertTrue(service.collect(notification("a")))
        assertFalse(service.collect(notification("무시")))
        assertEquals(listOf("a"), service.list().map { it.id })
    }

    @Test
    fun `같은 알림이 다시 와도 한 번만 저장하고 분류를 지우지 않는다`() {
        service.collect(notification("a"))
        service.classify("a", food)
        assertFalse(service.collect(notification("a")))
        assertEquals(food, service.list().single().category)
    }

    @Test
    fun `분류한 결제만 제출한다`() {
        service.collect(notification("a"))
        service.collect(notification("b"))
        service.classify("a", food)

        assertEquals(1, service.submit())
        assertEquals(listOf("a"), ledger.received.map { it.id })
        assertEquals(listOf("b"), service.list().map { it.id })
    }

    @Test
    fun `제출한 결제는 다시 보내지 않는다`() {
        service.collect(notification("a"))
        service.classify("a", food)
        service.submit()
        assertEquals(0, service.submit())
        assertEquals(1, ledger.received.size)
    }

    @Test
    fun `전송에 실패하면 결제가 목록에 남는다`() {
        service.collect(notification("a"))
        service.classify("a", food)
        ledger.fail = true
        assertFailsWith<IllegalStateException> { service.submit() }
        assertEquals(listOf("a"), service.list().map { it.id })
    }

    private fun notification(id: String) = AppNotification("test", "", id, Instant.EPOCH)

    private object FakeSource : PaymentSource {
        override fun parse(notification: AppNotification) =
            if (notification.text == "무시") null
            else Payment(notification.text, notification.postedAt, "가게", 1_000, "카드")
    }

    private class FakeStore : PaymentStore {
        private val items = linkedMapOf<String, Payment>()
        override fun addIfAbsent(payment: Payment) = items.putIfAbsent(payment.id, payment) == null
        override fun update(payment: Payment) { items[payment.id] = payment }
        override fun find(id: String) = items[id]
        override fun findUnsubmitted() = items.values.filter { !it.submitted }
    }

    private class FakeLedger : SharedLedger {
        val received = mutableListOf<Payment>()
        var fail = false
        override fun append(payments: List<Payment>) {
            check(!fail) { "전송 실패" }
            received += payments
        }
    }
}
