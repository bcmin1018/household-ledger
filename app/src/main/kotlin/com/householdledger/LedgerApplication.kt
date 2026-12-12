package com.householdledger

import android.app.Application
import com.householdledger.adapter.GoogleSheetLedger
import com.householdledger.adapter.PhonePaymentStore
import com.householdledger.adapter.TossPaymentSource
import com.householdledger.core.PaymentService
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

/** 객체를 만들어 서로 연결하는 유일한 곳입니다. */
class LedgerApplication : Application() {

    /** 알림이 새로 저장되면 화면에 알려 줍니다. */
    val paymentsChanged = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** 알림을 읽을 앱. 디버그 빌드에서는 adb로 보낸 시험 알림도 받습니다. */
    val watchedPackages: Set<String> =
        if (BuildConfig.DEBUG) setOf(TossPaymentSource.PACKAGE, "com.android.shell")
        else setOf(TossPaymentSource.PACKAGE)

    val paymentService: PaymentService by lazy {
        PaymentService(
            sources = listOf(TossPaymentSource(watchedPackages)),
            store = PhonePaymentStore(this),
            ledger = GoogleSheetLedger(BuildConfig.SHEET_SCRIPT_URL, BuildConfig.SHEET_ACCESS_KEY),
        )
    }
}
