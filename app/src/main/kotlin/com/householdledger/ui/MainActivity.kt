package com.householdledger.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.householdledger.adapter.PaymentNotificationListener

class MainActivity : ComponentActivity() {
    private val viewModel: InboxViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            var canRead by remember { mutableStateOf(canReadNotifications()) }
            LifecycleResumeEffect(Unit) {
                canRead = canReadNotifications()
                viewModel.refresh()
                onPauseOrDispose { }
            }
            MaterialTheme {
                InboxScreen(
                    state = state,
                    canReadNotifications = canRead,
                    onOpenSettings = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onClassify = viewModel::classify,
                    onSubmit = viewModel::submit,
                    onMessageShown = viewModel::messageShown,
                )
            }
        }
    }

    private fun Context.canReadNotifications(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        val listener = ComponentName(this, PaymentNotificationListener::class.java)
        return enabled.split(":").any { ComponentName.unflattenFromString(it) == listener }
    }
}
