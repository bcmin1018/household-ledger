package com.householdledger.core

import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 결제 내역을 엑셀과 구글 시트에서 바로 열리는 CSV로 바꿉니다. */
object PaymentCsv {
    private val HEADER = listOf("날짜", "대분류", "소분류", "내용", "금액", "카드", "결제ID")
    private val DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val KOREA = ZoneId.of("Asia/Seoul")

    /** 엑셀이 한글을 깨뜨리지 않도록 맨 앞에 붙이는 표시입니다. */
    private const val BOM = "\uFEFF"

    fun write(payments: List<Payment>): String =
        (listOf(HEADER.joinToString(",")) + payments.map(::row)).joinToString("\r\n", prefix = BOM, postfix = "\r\n")

    private fun row(payment: Payment): String = listOf(
        DATE.format(payment.paidAt.atZone(KOREA)),
        text(payment.category?.major.orEmpty()),
        text(payment.category?.minor.orEmpty()),
        text(payment.merchant),
        payment.amount.toString(),
        text(payment.cardName),
        text(payment.id),
    ).joinToString(",")

    /** 쉼표와 따옴표를 감싸고, 수식으로 실행될 수 있는 값은 글자로 만듭니다. */
    private fun text(value: String): String {
        val safe = if (value.firstOrNull() in FORMULA_STARTS) "'$value" else value
        return if (safe.any { it in "\",\r\n" }) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }

    private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')
}
