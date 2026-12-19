package com.pouya.povia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pouya.povia.data.AppSettings
import com.pouya.povia.data.AssistantState
import com.pouya.povia.data.PendingAction
import com.pouya.povia.data.ReplyMode
import com.pouya.povia.data.UiState
import com.pouya.povia.ui.components.MicButton
import com.pouya.povia.ui.components.PoviaCard
import com.pouya.povia.ui.components.PoviaLogo
import com.pouya.povia.ui.components.StatusPill
import com.pouya.povia.ui.theme.PoviaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    ui: UiState,
    settings: AppSettings,
    standbyOn: Boolean,
    onMic: () -> Unit,
    onSubmit: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleStandby: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onClearHistory: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    fun send() {
        if (input.isNotBlank()) {
            onSubmit(input)
            input = ""
            focus.clearFocus()
        }
    }
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PoviaColors.BgTop, PoviaColors.Bg)))
            .systemBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "POVIA", color = PoviaColors.Mint, fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "تنظیمات", tint = PoviaColors.Mint)
                }
            }
        }
        item { PoviaLogo(active = ui.state != AssistantState.READY) }
        item { StatusPill(ui.state) }

        item {
            PoviaCard {
                Text("فرمان تشخیص داده‌شده", color = PoviaColors.TextDim, style = MaterialTheme.typography.labelMedium)
                val shown = if (ui.state == AssistantState.LISTENING && ui.partial.isNotBlank()) ui.partial else ui.recognized
                Text(
                    shown.ifBlank { "—" },
                    color = PoviaColors.Text,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        if (ui.reply.isNotBlank() && settings.replyMode != ReplyMode.VOICE_ONLY) {
            item {
                PoviaCard {
                    Text("پاسخ POVIA", color = PoviaColors.TextDim, style = MaterialTheme.typography.labelMedium)
                    Text(
                        ui.reply, color = PoviaColors.Mint,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        val pending = ui.pending
        if (pending is PendingAction.Call) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PoviaColors.Mint, contentColor = PoviaColors.Bg)
                    ) { Text("تأیید تماس با ${pending.name}", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(26.dp)
                    ) { Text("لغو", color = PoviaColors.Text) }
                }
            }
        }

        ui.error?.let { err ->
            item {
                PoviaCard {
                    Text(err, color = PoviaColors.Warn)
                    TextButton(onClick = onMic) { Text("تلاش مجدد", color = PoviaColors.Mint) }
                }
            }
        }

        item { MicButton(ui.state, onMic) }

        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("یا فرمان را تایپ کن…", color = PoviaColors.TextDim) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PoviaColors.Mint,
                        unfocusedBorderColor = PoviaColors.Mint.copy(alpha = 0.25f),
                        cursorColor = PoviaColors.Mint,
                        focusedTextColor = PoviaColors.Text,
                        unfocusedTextColor = PoviaColors.Text
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() })
                )
                IconButton(onClick = { send() }) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال", tint = PoviaColors.Mint)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onToggleStandby,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp)
            ) {
                Text(
                    if (standbyOn) "توقف حالت آماده‌باش" else "فعال‌سازی حالت آماده‌باش",
                    color = PoviaColors.Mint, fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                "آماده‌باش یک اعلان دائمی با دکمه «گوش بده» می‌گذارد. شنود پیوسته و کلمه بیدارباش ندارد.",
                color = PoviaColors.TextDim,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "فرمان‌های اخیر", color = PoviaColors.Mint, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (ui.history.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) { Text("پاک کردن", color = PoviaColors.TextDim) }
                }
            }
        }
        if (ui.history.isEmpty()) {
            item { Text("هنوز فرمانی ثبت نشده.", color = PoviaColors.TextDim) }
        }
        items(ui.history) { h ->
            PoviaCard {
                Row(Modifier.fillMaxWidth()) {
                    Text(h.command, color = PoviaColors.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(timeFmt.format(Date(h.time)), color = PoviaColors.TextDim, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(4.dp))
                Text(h.reply, color = PoviaColors.TextDim, style = MaterialTheme.typography.bodySmall)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
