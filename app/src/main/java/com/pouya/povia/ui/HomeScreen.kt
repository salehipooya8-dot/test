
package com.pouya.povia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pouya.povia.data.*
import com.pouya.povia.ui.components.*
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
    onClearHistory: () -> Unit,
    onOpenAccessibility: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun send() {
        if (input.isNotBlank()) {
            onSubmit(input)
            input = ""
            focus.clearFocus()
        }
    }

    val listening = ui.state == AssistantState.LISTENING

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF102D20),
                        Color(0xFF071A12),
                        Color(0xFF030B07)
                    )
                )
            )
            .systemBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(
            horizontal = 22.dp,
            vertical = 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        // TOP BAR
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = "منو",
                        tint = PoviaColors.Mint
                    )
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "P O V I A",
                    color = PoviaColors.Mint,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )

                Spacer(Modifier.weight(1f))

                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "تنظیمات",
                        tint = PoviaColors.Mint
                    )
                }
            }
        }

        // GREETING
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "سلام، خوش اومدی",
                    color = PoviaColors.Text,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    when (ui.state) {
                        AssistantState.READY -> "من آماده‌ام. چه کاری برات انجام بدم؟"
                        AssistantState.LISTENING -> "دارم گوش می‌دم..."
                        AssistantState.PROCESSING -> "در حال پردازش درخواستت..."
                        AssistantState.EXECUTING -> "در حال انجام فرمان..."
                    },
                    color = PoviaColors.TextDim,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // STATUS
        item {
            StatusPill(ui.state)
        }

        // MAIN LOGO
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                PoviaLogo(
                    size = 230.dp,
                    active = listening || ui.state == AssistantState.PROCESSING
                )
            }
        }

        // VOICE VISUALIZER
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val heights = listOf(
                    12, 22, 32, 18, 38, 25, 15, 34, 20, 40,
                    18, 28, 14, 35, 22, 38, 16, 29, 12
                )

                heights.forEachIndexed { index, height ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(3.dp)
                            .height(
                                if (listening) (height + (index % 3) * 3).dp
                                else 5.dp
                            )
                            .clip(CircleShape)
                            .background(
                                if (listening) PoviaColors.Mint
                                else PoviaColors.Mint.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }

        // MICROPHONE
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                MicButton(ui.state, onMic)

                Text(
                    if (listening) "برای توقف لمس کن"
                    else "برای صحبت کردن لمس کن",
                    color = PoviaColors.TextDim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // RECOGNIZED COMMAND
        if (ui.recognized.isNotBlank() || ui.partial.isNotBlank()) {
            item {
                PoviaCard {
                    Text(
                        "فرمان تشخیص داده‌شده",
                        color = PoviaColors.TextDim,
                        fontSize = 12.sp
                    )

                    Text(
                        if (listening && ui.partial.isNotBlank())
                            ui.partial else ui.recognized,
                        color = PoviaColors.Text,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // RESPONSE
        if (
            ui.reply.isNotBlank() &&
            settings.replyMode != ReplyMode.VOICE_ONLY
        ) {
            item {
                PoviaCard {
                    Text(
                        "پاسخ POVIA",
                        color = PoviaColors.Mint,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        ui.reply,
                        color = PoviaColors.Text,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        // PENDING ACTION
        val pending = ui.pending

        if (pending != null) {
            item {
                PoviaCard {
                    Text(
                        "تأیید عملیات",
                        color = PoviaColors.Warn,
                        fontWeight = FontWeight.Bold
                    )

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PoviaColors.Mint,
                            contentColor = PoviaColors.Bg
                        )
                    ) {
                        Text(
                            when (pending) {
                                is PendingAction.Call ->
                                    "تأیید تماس با ${pending.name}"

                                is PendingAction.SendMessage ->
                                    "تأیید ارسال به ${pending.name}"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("لغو عملیات")
                    }
                }
            }
        }

        // ERROR
        ui.error?.let { error ->
            item {
                PoviaCard {
                    Text(error, color = PoviaColors.Warn)

                    TextButton(onClick = onMic) {
                        Text("تلاش مجدد", color = PoviaColors.Mint)
                    }
                }
            }
        }

        // ACCESSIBILITY
        if (ui.needsAccessibility) {
            item {
                PoviaCard {
                    Text(
                        "برای این عملیات دسترسی‌پذیری POVIA باید فعال باشد.",
                        color = PoviaColors.Warn
                    )

                    TextButton(onClick = onOpenAccessibility) {
                        Text(
                            "فعال‌سازی دسترسی‌پذیری",
                            color = PoviaColors.Mint
                        )
                    }
                }
            }
        }

        // TEXT INPUT
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            "پیامت رو بنویس...",
                            color = PoviaColors.TextDim
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PoviaColors.Mint,
                        unfocusedBorderColor = PoviaColors.Mint.copy(alpha = 0.3f),
                        cursorColor = PoviaColors.Mint,
                        focusedTextColor = PoviaColors.Text,
                        unfocusedTextColor = PoviaColors.Text
                    ),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = { send() }
                    )
                )

                IconButton(onClick = { send() }) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "ارسال",
                        tint = PoviaColors.Mint
                    )
                }
            }
        }

        // STANDBY
        item {
            PoviaCard {
                Text(
                    "حالت آماده‌باش",
                    color = PoviaColors.Text,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "وضعیت: ${if (standbyOn) "فعال" else "غیرفعال"}",
                    color = PoviaColors.TextDim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 5.dp)
                )

                Button(
                    onClick = onToggleStandby,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PoviaColors.SurfaceHigh,
                        contentColor = PoviaColors.Mint
                    )
                ) {
                    Text(
                        if (standbyOn) "توقف آماده‌باش"
                        else "فعال‌سازی آماده‌باش"
                    )
                }

                Text(
                    "آماده‌باش فعلی شنود پیوسته یا کلمه بیدارباش ندارد.",
                    color = PoviaColors.TextDim,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // HISTORY
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "فرمان‌های اخیر",
                    color = PoviaColors.Mint,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                if (ui.history.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text("پاک کردن", color = PoviaColors.TextDim)
                    }
                }
            }
        }

        if (ui.history.isEmpty()) {
            item {
                Text(
                    "هنوز فرمانی ثبت نشده.",
                    color = PoviaColors.TextDim,
                    fontSize = 13.sp
                )
            }
        }

        items(ui.history) { history ->
            PoviaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        history.command,
                        color = PoviaColors.Text,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        timeFmt.format(Date(history.time)),
                        color = PoviaColors.TextDim,
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    history.reply,
                    color = PoviaColors.TextDim,
                    fontSize = 12.sp
                )
            }
        }

        item {
            Spacer(Modifier.height(25.dp))

            Text(
                "POVIA  •  PERSONAL VIRTUAL ASSISTANT",
                color = PoviaColors.TextDim.copy(alpha = 0.5f),
                fontSize = 9.sp,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}
