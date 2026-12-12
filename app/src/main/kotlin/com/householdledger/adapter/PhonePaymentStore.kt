package com.householdledger.adapter

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.householdledger.core.Category
import com.householdledger.core.Payment
import com.householdledger.core.PaymentStore
import java.time.Instant

class PhonePaymentStore(context: Context) :
    SQLiteOpenHelper(context, "payments.db", null, 1), PaymentStore {

    override fun onCreate(db: SQLiteDatabase) = db.execSQL(
        """
        CREATE TABLE payment (
            id TEXT PRIMARY KEY,
            paid_at INTEGER NOT NULL,
            merchant TEXT NOT NULL,
            amount INTEGER NOT NULL,
            card_name TEXT NOT NULL,
            category_major TEXT,
            category_minor TEXT,
            submitted INTEGER NOT NULL
        )
        """.trimIndent(),
    )

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    override fun addIfAbsent(payment: Payment): Boolean =
        writableDatabase.insertWithOnConflict(
            "payment", null, payment.toValues(), SQLiteDatabase.CONFLICT_IGNORE,
        ) != -1L

    override fun update(payment: Payment) {
        writableDatabase.update("payment", payment.toValues(), "id = ?", arrayOf(payment.id))
    }

    override fun find(id: String): Payment? = query("id = ?", arrayOf(id)).firstOrNull()

    override fun findUnsubmitted(): List<Payment> = query("submitted = 0", emptyArray())

    private fun query(where: String, args: Array<String>): List<Payment> =
        readableDatabase.query("payment", null, where, args, null, null, null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.toPayment()) }
        }

    private fun Payment.toValues() = ContentValues().apply {
        put("id", id)
        put("paid_at", paidAt.toEpochMilli())
        put("merchant", merchant)
        put("amount", amount)
        put("card_name", cardName)
        put("category_major", category?.major)
        put("category_minor", category?.minor)
        put("submitted", if (submitted) 1 else 0)
    }

    private fun Cursor.toPayment(): Payment {
        fun text(name: String): String? = getString(getColumnIndexOrThrow(name))
        fun number(name: String): Long = getLong(getColumnIndexOrThrow(name))
        val major = text("category_major")
        val minor = text("category_minor")
        return Payment(
            id = text("id")!!,
            paidAt = Instant.ofEpochMilli(number("paid_at")),
            merchant = text("merchant")!!,
            amount = number("amount"),
            cardName = text("card_name")!!,
            category = if (major != null && minor != null) Category(major, minor) else null,
            submitted = number("submitted") == 1L,
        )
    }
}
