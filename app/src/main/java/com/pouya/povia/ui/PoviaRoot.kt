package com.pouya.povia.ui

import android.Manifest
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pouya.povia.AssistantViewModel
import com.pouya.povia.ui.theme.PoviaColors
import com.pouya.povia.utils.PermissionManager
import com.pouya.povia.utils.startSafely

@Composable
fun PoviaRoot(vm: AssistantViewModel) {
    val ctx = LocalContext.current
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val ttsOk by vm.ttsAvailable.collectAsStateWithLifecycle()
    val standby by vm.standbyOn.collectAsStateWithLifecycle()
    val bubble by vm.bubbleOn.collectAsStateWithLifecycle()
    val auto by vm.autoListen.collectAsStateWithLifecycle()

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var pendingBubble by rememberSaveable { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var rationale by remember { mutableStateOf<Rationale?>(null) }
    var afterGrant by remember { mutableStateOf<(() -> Unit)?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        val next = afterGrant
        afterGrant = null
        if (ok) next?.invoke() else {
            Toast.makeText(
                ctx, "مجوز داده نشد. از «تنظیمات برنامه» می‌توانی دستی روشنش کنی.", Toast.LENGTH_LONG
            ).show()
        }
        tick++
    }

    /** Explains why a permission is needed, then requests it, then runs [then]. */
    fun ensure(permission: String, then: () -> Unit) {
        if (PermissionManager.granted(ctx, permission)) {
            then()
            return
        }
        val (title, why) = PermissionManager.explain(permission)
        rationale = Rationale(title, why, "ادامه") {
            afterGrant = then
            launcher.launch(permission)
        }
    }

    fun ensureNotifications(then: () -> Unit) {
        if (Build.VERSION.SDK_INT >= 33) ensure(Manifest.permission.POST_NOTIFICATIONS, then) else then()
    }

    fun toggleStandby() {
        if (standby) vm.setStandby(false) else {
            ensure(Manifest.permission.RECORD_AUDIO) { ensureNotifications { vm.setStandby(true) } }
        }
    }

    fun toggleBubble() {
        if (bubble) {
            vm.setBubble(false)
        } else if (Settings.canDrawOverlays(ctx)) {
            vm.setBubble(true)
        } else {
            rationale = Rationale(
                "نمایش روی برنامه‌های دیگر",
                "حباب شناور باید روی برنامه‌های دیگر دیده شود. در صفحه بعد POVIA را پیدا کن و اجازه را روشن کن، سپس برگرد.",
                "باز کردن تنظیمات"
            ) {
                pendingBubble = true
                ctx.startSafely(PermissionManager.overlayIntent(ctx))
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        tick++
        if (pendingBubble) {
            pendingBubble = false
            if (Settings.canDrawOverlays(ctx)) vm.setBubble(true)
        }
    }

    LaunchedEffect(Unit) {
        vm.permissionRequests.collect { perm -> ensure(perm) {} }
    }
    LaunchedEffect(auto) {
        if (auto) {
            vm.autoListen.value = false
            ensure(Manifest.permission.RECORD_AUDIO) { vm.startListening() }
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Crossfade(targetState = showSettings, label = "screens") { settingsOpen ->
        if (settingsOpen) {
            val items = remember(tick) { PermissionManager.items(ctx) }
            val ignoring = remember(tick) { PermissionManager.ignoringBatteryOptimizations(ctx) }
            SettingsScreen(
                settings = settings,
                ttsAvailable = ttsOk,
                standbyOn = standby,
                bubbleOn = bubble,
                permissions = items,
                ignoringBattery = ignoring,
                onBack = { showSettings = false },
                onUpdate = { vm.updateSettings(it) },
                onToggleBubble = { toggleBubble() },
                onToggleStandby = { toggleStandby() },
                onGrant = { item ->
                    if (item.kind == PermissionManager.Kind.OVERLAY) toggleBubbleOrOpenOverlay(ctx)
                    else item.permission?.let { p -> ensure(p) {} }
                },
                onTestVoice = { vm.testVoice() },
                onClearHistory = { vm.clearHistory() },
                onOpen = { ctx.startSafely(it) }
            )
        } else {
            HomeScreen(
                ui = ui,
                settings = settings,
                standbyOn = standby,
                onMic = { ensure(Manifest.permission.RECORD_AUDIO) { vm.toggleMic() } },
                onSubmit = { vm.submit(it) },
                onOpenSettings = { showSettings = true },
                onToggleStandby = { toggleStandby() },
                onConfirm = { vm.confirm() },
                onCancel = { vm.cancel() },
                onClearHistory = { vm.clearHistory() }
            )
        }
    }

    rationale?.let { r ->
        AlertDialog(
            onDismissRequest = { rationale = null },
            containerColor = PoviaColors.Surface,
            title = { Text(r.title, color = PoviaColors.Text) },
            text = { Text(r.text, color = PoviaColors.TextDim) },
            confirmButton = {
                TextButton(onClick = { rationale = null; r.action() }) {
                    Text(r.confirmLabel, color = PoviaColors.Mint)
                }
            },
            dismissButton = {
                TextButton(onClick = { rationale = null }) { Text("بعداً", color = PoviaColors.TextDim) }
            }
        )
    }
}

private fun toggleBubbleOrOpenOverlay(ctx: android.content.Context) {
    ctx.startSafely(PermissionManager.overlayIntent(ctx))
}
