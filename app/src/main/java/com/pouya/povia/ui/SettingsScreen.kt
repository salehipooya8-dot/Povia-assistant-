package com.pouya.povia.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pouya.povia.data.AppSettings
import com.pouya.povia.data.ReplyMode
import com.pouya.povia.ui.components.PoviaCard
import com.pouya.povia.ui.components.SectionTitle
import com.pouya.povia.ui.components.SwitchRow
import com.pouya.povia.ui.theme.PoviaColors
import com.pouya.povia.utils.PermissionManager

@Composable
fun SettingsScreen(
    settings: AppSettings,
    ttsAvailable: Boolean,
    standbyOn: Boolean,
    bubbleOn: Boolean,
    permissions: List<PermissionManager.Item>,
    ignoringBattery: Boolean,
    onBack: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onToggleBubble: () -> Unit,
    onToggleStandby: () -> Unit,
    onGrant: (PermissionManager.Item) -> Unit,
    onTestVoice: () -> Unit,
    onClearHistory: () -> Unit,
    onOpen: (Intent) -> Unit
) {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PoviaColors.BgTop, PoviaColors.Bg)))
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = PoviaColors.Mint)
            }
            Text("تنظیمات", color = PoviaColors.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        SectionTitle("سرویس‌ها")
        PoviaCard {
            SwitchRow(
                "حباب شناور", "نمایش روی برنامه‌های دیگر؛ لمس = باز شدن POVIA و شنود، لمس طولانی = شنود در همان‌جا",
                bubbleOn
            ) { onToggleBubble() }
            SwitchRow(
                "سرویس صوتی (آماده‌باش)", "اعلان دائمی با دکمه شنود. بدون کلمه بیدارباش.",
                standbyOn
            ) { onToggleStandby() }
        }

        SectionTitle("صدای پاسخ")
        PoviaCard {
            var vol by remember(settings.ttsVolume) { mutableFloatStateOf(settings.ttsVolume) }
            var rate by remember(settings.ttsRate) { mutableFloatStateOf(settings.ttsRate) }
            Text("بلندی صدا", color = PoviaColors.Text)
            Slider(
                value = vol, onValueChange = { vol = it }, valueRange = 0.2f..1f,
                onValueChangeFinished = { onUpdate { s -> s.copy(ttsVolume = vol) } },
                colors = SliderDefaults.colors(thumbColor = PoviaColors.Mint, activeTrackColor = PoviaColors.Mint)
            )
            Text("سرعت صحبت", color = PoviaColors.Text)
            Slider(
                value = rate, onValueChange = { rate = it }, valueRange = 0.5f..1.5f,
                onValueChangeFinished = { onUpdate { s -> s.copy(ttsRate = rate) } },
                colors = SliderDefaults.colors(thumbColor = PoviaColors.Mint, activeTrackColor = PoviaColors.Mint)
            )
            OutlinedButton(onClick = onTestVoice, shape = RoundedCornerShape(24.dp)) {
                Text("آزمایش صدا", color = PoviaColors.Mint)
            }
            if (!ttsAvailable) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "صدای این زبان روی گوشی نصب نیست؛ پاسخ‌ها فقط نوشتاری نمایش داده می‌شوند. از تنظیمات تبدیل متن به گفتار، صدای فارسی را نصب کن.",
                    color = PoviaColors.Warn, style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = { onOpen(Intent("com.android.settings.TTS_SETTINGS")) },
                    shape = RoundedCornerShape(24.dp)
                ) { Text("تنظیمات تبدیل متن به گفتار", color = PoviaColors.Mint) }
            }
        }

        SectionTitle("زبان تشخیص گفتار")
        PoviaCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("fa-IR" to "فارسی", "en-US" to "English").forEach { (tag, label) ->
                    FilterChip(
                        selected = settings.language == tag,
                        onClick = { onUpdate { s -> s.copy(language = tag) } },
                        label = { Text(label) },
                        colors = chipColors()
                    )
                }
            }
        }

        SectionTitle("نحوه پاسخ‌گویی")
        PoviaCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ReplyMode.VOICE_AND_TEXT to "صوتی و متنی",
                    ReplyMode.TEXT_ONLY to "فقط متنی",
                    ReplyMode.VOICE_ONLY to "فقط صوتی"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = settings.replyMode == mode,
                        onClick = { onUpdate { s -> s.copy(replyMode = mode) } },
                        label = { Text(label) },
                        colors = chipColors()
                    )
                }
            }
            SwitchRow("ذخیره تاریخچه فرمان‌ها", "فقط متن فرمان و پاسخ، روی همین گوشی", settings.saveHistory) { v ->
                onUpdate { s -> s.copy(saveHistory = v) }
            }
            OutlinedButton(onClick = onClearHistory, shape = RoundedCornerShape(24.dp)) {
                Text("پاک کردن تاریخچه", color = PoviaColors.Mint)
            }
        }

        SectionTitle("مجوزهای موردنیاز")
        PoviaCard {
            permissions.forEachIndexed { index, p ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            p.title + if (p.required) " (ضروری)" else " (اختیاری)",
                            color = PoviaColors.Text, fontWeight = FontWeight.SemiBold
                        )
                        Text(p.why, color = PoviaColors.TextDim, style = MaterialTheme.typography.bodySmall)
                    }
                    if (p.granted) {
                        Text("فعال", color = PoviaColors.Mint, fontWeight = FontWeight.Bold)
                    } else {
                        Button(
                            onClick = { onGrant(p) },
                            colors = ButtonDefaults.buttonColors(containerColor = PoviaColors.Mint, contentColor = PoviaColors.Bg)
                        ) { Text("اعطا") }
                    }
                }
            }
        }

        SectionTitle("راهنمای فعال‌سازی دسترسی‌ها")
        PoviaCard {
            Text(
                "۱) میکروفون را اجازه بده تا فرمان صوتی کار کند.\n" +
                    "۲) برای حباب، «نمایش روی برنامه‌های دیگر» را روشن کن.\n" +
                    "۳) اگر اندروید یا سازنده گوشی اجازه را به‌طور دائمی رد کرده، از «تنظیمات برنامه» وارد Permissions شو و دستی روشنش کن.\n" +
                    "۴) در Honor/MagicOS: تنظیمات ← باتری ← راه‌اندازی برنامه ← POVIA ← «مدیریت دستی» و هر سه گزینه (راه‌اندازی خودکار، راه‌اندازی ثانویه، اجرا در پس‌زمینه) را روشن کن. اگر گزینه «پنجره بازشو در پس‌زمینه» دیدی آن را هم اجازه بده.\n" +
                    "۵) برای تشخیص گفتار فارسی، برنامه Google و بسته زبان فارسی آن باید روی گوشی فعال باشد.",
                color = PoviaColors.TextDim, style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onOpen(PermissionManager.appDetailsIntent(ctx)) }, shape = RoundedCornerShape(24.dp)) {
                Text("تنظیمات برنامه", color = PoviaColors.Mint)
            }
        }

        SectionTitle("مصرف باتری")
        PoviaCard {
            Text(
                if (ignoringBattery) "POVIA از بهینه‌سازی باتری مستثنی است؛ سرویس‌ها کمتر کشته می‌شوند."
                else "بهینه‌سازی باتری برای POVIA فعال است و ممکن است حباب یا سرویس در پس‌زمینه بسته شود.",
                color = PoviaColors.Text
            )
            Text(
                "POVIA فقط هنگام شنود از میکروفون استفاده می‌کند و در حالت آماده‌باش شنود پیوسته ندارد، پس مصرف باتری آن ناچیز است.",
                color = PoviaColors.TextDim, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onOpen(PermissionManager.batteryIntent()) }, shape = RoundedCornerShape(24.dp)) {
                Text("تنظیمات بهینه‌سازی باتری", color = PoviaColors.Mint)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = PoviaColors.Mint,
    selectedLabelColor = PoviaColors.Bg,
    labelColor = PoviaColors.Text
)
