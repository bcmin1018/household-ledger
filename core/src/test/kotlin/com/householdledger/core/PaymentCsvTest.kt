package com.householdledger.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class PaymentCsvTest {
    @Test
    fun `제목 줄과 결제를 한국 날짜로 적는다`() {
        val csv = PaymentCsv.write(listOf(payment("튼튼식당")))
        assertEquals(
            "\uFEFF날짜,대분류,소분류,내용,금액,카드,결제ID\r\n2026-12-13,식비,외식비,튼튼식당,34000,카드,id1\r\n",
            csv,
        )
    }

    @Test
    fun `쉼표와 따옴표가 있어도 칸이 밀리지 않는다`() {
        assertEquals("\"튼튼, \"\"본점\"\"\"", merchantCell("튼튼, \"본점\""))
    }

    @Test
    fun `수식처럼 시작하는 가맹점은 글자로 적는다`() {
        assertEquals("'=1+1", merchantCell("=1+1"))
        assertEquals("'@가게", merchantCell("@가게"))
    }

    private fun merchantCell(merchant: String) =
        PaymentCsv.write(listOf(payment(merchant))).lines()[1].removePrefix("2026-12-13,식비,외식비,").removeSuffix(",34000,카드,id1")

    /** UTC로는 12일이지만 한국은 13일인 시각입니다. */
    private fun payment(merchant: String) =
        Payment("id1", Instant.parse("2026-12-12T15:30:00Z"), merchant, 34_000, "카드", Category("식비", "외식비"))
}
