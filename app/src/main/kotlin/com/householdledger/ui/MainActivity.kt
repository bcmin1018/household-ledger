package com.householdledger.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.ShareCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.householdledger.adapter.PaymentNotificationListener

class MainActivity : ComponentActivity() {
    private val viewModel: InboxViewModel by viewModels()
    private val chooseSaveLocation =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { it?.let(viewModel::saveTo) }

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
            LaunchedEffect(state.export) {
                state.export?.shareFile?.let { file ->
                    openShareSheet(file)
                    viewModel.shareOpened()
                }
            }
            MaterialTheme {
                InboxScreen(
                    state = state,
                    canReadNotifications = canRead,
                    onOpenSettings = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onClassify = viewModel::classify,
                    onSaveFile = { chooseSaveLocation.launch(viewModel.newFileName()) },
                    onShare = viewModel::share,
                    onFinishExport = viewModel::finishExport,
                    onMessageShown = viewModel::messageShown,
                )
            }
        }
    }

    /**
     * text/csv로 보내면 카카오톡에 파일로 전달되지 않아, 일반 파일 형식으로 보냅니다.
     * 받는 앱은 파일 이름의 .csv로 종류를 압니다.
     */
    private fun openShareSheet(file: Uri) {
        ShareCompat.IntentBuilder(this)
            .setType("application/octet-stream")
            .setStream(file)
            .setChooserTitle("가계부 공유")
            .startChooser()
    }

    private fun Context.canReadNotifications(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        val listener = ComponentName(this, PaymentNotificationListener::class.java)
        return enabled.split(":").any { ComponentName.unflattenFromString(it) == listener }
    }
}
