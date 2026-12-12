package com.householdledger.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.householdledger.core.Category
import com.householdledger.core.ExpenseCategories
import com.householdledger.core.Payment
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val paidAtFormat = DateTimeFormatter.ofPattern("M월 d일 (E) HH:mm", Locale.KOREAN)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    state: InboxState,
    canReadNotifications: Boolean,
    onOpenSettings: () -> Unit,
    onClassify: (Payment, Category) -> Unit,
    onSaveFile: () -> Unit,
    onShare: () -> Unit,
    onFinishExport: (clear: Boolean) -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<Payment?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("정리할 결제 ${state.payments.size}건") }) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            val canExport = state.readyCount > 0 && !state.exporting
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onSaveFile, enabled = canExport) { Text("파일로 저장") }
                Button(onClick = onShare, enabled = canExport, modifier = Modifier.weight(1f)) {
                    Text(if (state.exporting) "파일 만드는 중" else "분류한 ${state.readyCount}건 공유")
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            if (!canReadNotifications) PermissionCard(onOpenSettings)
            if (state.payments.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("정리할 결제가 없습니다", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.payments, key = { it.id }) { payment ->
                        PaymentCard(payment) { editing = payment }
                    }
                }
            }
        }
    }

    // 안드로이드는 공유가 끝났는지 알려 주지 않으므로 직접 물어봅니다.
    state.export?.takeIf { it.shareFile == null }?.let { export ->
        AlertDialog(
            onDismissRequest = { onFinishExport(false) },
            title = { Text("목록에서 정리할까요?") },
            text = { Text("CSV로 내보낸 ${export.paymentIds.size}건입니다. 파일을 잘 보냈거나 저장했을 때만 정리해 주세요.") },
            confirmButton = { TextButton(onClick = { onFinishExport(true) }) { Text("정리하기") } },
            dismissButton = { TextButton(onClick = { onFinishExport(false) }) { Text("남겨 두기") } },
        )
    }

    editing?.let { payment ->
        ModalBottomSheet(
            onDismissRequest = { editing = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            CategoryPicker(payment) { category ->
                onClassify(payment, category)
                editing = null
            }
        }
    }
}

@Composable
private fun PermissionCard(onOpenSettings: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("토스 결제 알림을 읽으려면 알림 접근을 허용해 주세요")
            Button(onClick = onOpenSettings, modifier = Modifier.padding(top = 8.dp)) { Text("설정 열기") }
        }
    }
}

@Composable
private fun PaymentCard(payment: Payment, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(payment.merchant, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("%,d원".format(payment.amount), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                paidAtFormat.format(payment.paidAt.atZone(ZoneId.systemDefault())),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val category = payment.category
            Text(
                if (category == null) "분류 고르기" else "${category.major} > ${category.minor}",
                fontWeight = FontWeight.Medium,
                color = if (category == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPicker(payment: Payment, onPick: (Category) -> Unit) {
    var major by remember(payment.id) { mutableStateOf(payment.category?.major) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("${payment.merchant}  ${"%,d원".format(payment.amount)}", style = MaterialTheme.typography.titleMedium)
        val selected = major
        if (selected == null) {
            Text("대분류")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseCategories.all.keys.forEach { name ->
                    FilterChip(selected = false, onClick = { major = name }, label = { Text(name) })
                }
            }
        } else {
            FilterChip(selected = true, onClick = { major = null }, label = { Text("$selected  (바꾸기)") })
            Text("소분류")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseCategories.all[selected].orEmpty().forEach { name ->
                    FilterChip(
                        selected = payment.category == Category(selected, name),
                        onClick = { onPick(Category(selected, name)) },
                        label = { Text(name) },
                    )
                }
            }
        }
    }
}
