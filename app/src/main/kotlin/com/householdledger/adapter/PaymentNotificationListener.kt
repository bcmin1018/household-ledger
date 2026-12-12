package com.householdledger.adapter

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.householdledger.LedgerApplication
import com.householdledger.core.AppNotification
import java.time.Instant
import java.util.concurrent.Executors

/** 폰에 뜨는 알림 중 정해 둔 앱의 것만 PaymentService에 넘깁니다. */
class PaymentNotificationListener : NotificationListenerService() {
    private val worker = Executors.newSingleThreadExecutor()
    private val app get() = application as LedgerApplication

    /** 꺼져 있던 동안 온 알림도 놓치지 않도록, 연결되면 떠 있는 알림을 한 번 훑습니다. */
    override fun onListenerConnected() {
        activeNotifications?.forEach(::handle)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn)

    private fun handle(sbn: StatusBarNotification) {
        if (sbn.packageName !in app.watchedPackages) return
        val extras = sbn.notification.extras
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
        val time = sbn.notification.`when`.takeIf { it > 0 } ?: sbn.postTime
        val notification = AppNotification(
            packageName = sbn.packageName,
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
            text = text?.toString().orEmpty(),
            postedAt = Instant.ofEpochMilli(time),
        )
        worker.execute {
            try {
                if (app.paymentService.collect(notification)) app.paymentsChanged.tryEmit(Unit)
            } catch (e: Exception) {
                Log.e("PaymentNotification", "결제 알림을 저장하지 못했습니다", e)
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
