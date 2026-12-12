package com.householdledger.adapter

import com.householdledger.core.Payment
import com.householdledger.core.SharedLedger
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** sheet/Code.gs를 배포한 Apps Script 주소로 결제를 보냅니다. */
class GoogleSheetLedger(
    private val scriptUrl: String,
    private val accessKey: String,
) : SharedLedger {

    override fun append(payments: List<Payment>) {
        if (scriptUrl.isBlank()) throw IOException("구글 시트가 아직 연결되지 않았습니다")

        val rows = JSONArray()
        payments.forEach { payment ->
            rows.put(
                JSONObject()
                    .put("id", payment.id)
                    .put("date", DATE.format(payment.paidAt.atZone(KOREA)))
                    .put("major", payment.category?.major)
                    .put("minor", payment.category?.minor)
                    .put("merchant", payment.merchant)
                    .put("amount", payment.amount)
                    .put("card", payment.cardName),
            )
        }
        val response = post(JSONObject().put("key", accessKey).put("payments", rows).toString())

        val result = try {
            JSONObject(response)
        } catch (e: JSONException) {
            throw IOException("구글 시트의 응답을 읽지 못했습니다", e)
        }
        if (!result.optBoolean("ok")) {
            throw IOException("구글 시트가 거절했습니다: ${result.optString("error")}")
        }
    }

    private fun post(body: String): String {
        val connection = URL(scriptUrl).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toByteArray()) }
            // Apps Script는 결과를 다른 주소로 넘겨 줍니다. 이동은 자동으로 처리됩니다.
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("구글 시트 전송 실패 (${connection.responseCode})")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        val KOREA: ZoneId = ZoneId.of("Asia/Seoul")
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")
    }
}
