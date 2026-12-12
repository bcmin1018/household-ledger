package com.householdledger.adapter

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.householdledger.core.Payment
import com.householdledger.core.PaymentCsv
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 결제를 CSV 파일로 내보냅니다. */
class PaymentExporter(private val context: Context) {

    fun fileName(): String = "가계부_${LocalDateTime.now().format(FILE_TIME)}.csv"

    /** 사용자가 고른 위치에 저장합니다. */
    fun save(payments: List<Payment>, target: Uri) {
        val output = context.contentResolver.openOutputStream(target, "wt") ?: throw IOException("파일을 열 수 없습니다")
        output.use { it.write(PaymentCsv.write(payments).toByteArray()) }
    }

    /** 공유용 파일을 만들고, 공유받은 앱만 읽을 수 있는 주소를 돌려줍니다. */
    fun createShareFile(payments: List<Payment>): Uri {
        val folder = File(context.cacheDir, "exports").apply { mkdirs() }
        deleteOldFiles(folder)
        val file = File(folder, fileName())
        file.writeText(PaymentCsv.write(payments))
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    /** 결제 내역이 폰에 쌓이지 않게 하루 지난 파일은 지웁니다. 방금 공유한 파일은 아직 읽는 중일 수 있어 남깁니다. */
    private fun deleteOldFiles(folder: File) {
        val yesterday = System.currentTimeMillis() - 24 * 60 * 60 * 1000
        folder.listFiles()?.filter { it.lastModified() < yesterday }?.forEach { it.delete() }
    }

    private companion object {
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss")
    }
}
