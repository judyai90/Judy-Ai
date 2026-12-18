package com.judy.ai.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.judy.ai.AssistantState
import com.judy.ai.JudyApp
import com.judy.ai.Phase
import com.judy.ai.service.WakeWordService
import com.judy.ai.speech.VoskModel
import com.judy.ai.ui.theme.JudyGradient
import com.judy.ai.ui.theme.Pink
import com.judy.ai.ui.theme.Purple
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JudyRoot(app: JudyApp, interactor: Interactor) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.Filled.Home, null) }, label = { Text("خانه") })
                    NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Filled.History, null) }, label = { Text("تاریخچه") })
                    NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.Filled.Settings, null) }, label = { Text("تنظیمات") })
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> HomeScreen(app, interactor)
                    1 -> HistoryScreen(app)
                    else -> SettingsScreen(app)
                }
            }
        }
    }
}

private fun startJudy(ctx: Context) {
    ContextCompat.startForegroundService(ctx, Intent(ctx, WakeWordService::class.java))
}

private fun phaseText(p: Phase) = when (p) {
    Phase.IDLE -> "برای بیدار کردن جودی روی دایره بزن"
    Phase.LOADING -> "در حال آماده‌سازی…"
    Phase.LISTENING_WAKE -> "منتظرم بگی «جودی»…"
    Phase.LISTENING_COMMAND -> "دارم گوش می‌دم…"
    Phase.THINKING -> "دارم فکر می‌کنم…"
    Phase.SPEAKING -> "دارم جواب می‌دم…"
    Phase.ERROR -> "مشکلی پیش اومد"
}

@Composable
fun HomeScreen(app: JudyApp, interactor: Interactor) {
    val ctx = LocalContext.current
    val phase by AssistantState.phase.collectAsState()
    val running by AssistantState.serviceRunning.collectAsState()
    val error by AssistantState.error.collectAsState()
    val persianOk by app.speaker.persianOk.collectAsState()
    val history by app.history.items.collectAsState()
    var input by remember { mutableStateOf("") }

    val perms = remember {
        buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.RECORD_AUDIO] == true) startJudy(ctx)
        else AssistantState.error.value = "بدون مجوز میکروفون نمی‌تونم گوش بدم."
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) interactor.pushToTalk() else AssistantState.error.value = "بدون مجوز میکروفون نمی‌تونم گوش بدم."
    }
    fun toggle() {
        if (running) ctx.stopService(Intent(ctx, WakeWordService::class.java))
        else { AssistantState.error.value = null; launcher.launch(perms) }
    }

    val active = phase != Phase.IDLE
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        1f, if (active) 1.12f else 1.03f,
        infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale"
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("JUDY AI", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Purple)
        Text("جودی، دستیار صوتی شما", color = Pink)
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.size(190.dp).scale(scale).clip(CircleShape)
                .background(JudyGradient).clickable { toggle() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Mic, null, tint = Color.White, modifier = Modifier.size(72.dp)) }
        Spacer(Modifier.height(16.dp))
        Text(phaseText(phase), fontSize = 16.sp, textAlign = TextAlign.Center)
        Text(
            if (running) "گوش‌دادن پس‌زمینه: روشن (برای توقف روی دایره بزن)" else "گوش‌دادن پس‌زمینه: خاموش",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = .6f)
        )

        if (!VoskModel.hasBundledModel(ctx)) Warn("مدل فارسی بیدارباش داخل این APK نیست؛ بیدارباش صوتی کار نمی‌کند. راهنمای نصب را ببین.")
        if (!persianOk) Warn("موتور صدای فارسی (TTS) روی گوشی پیدا نشد؛ جودی نمی‌تونه حرف بزنه. در تنظیمات اپ دکمه «تنظیمات TTS گوشی» را بزن.")
        error?.let { Warn(it) }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                input, { input = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("با جودی تایپ کن…") }, singleLine = true,
                shape = RoundedCornerShape(24.dp)
            )
            IconButton({ interactor.sendText(input); input = "" }) { Icon(Icons.AutoMirrored.Filled.Send, "ارسال", tint = Purple) }
            FilledIconButton(
                {
                    if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
                        == android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) interactor.pushToTalk() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Pink)
            ) { Icon(Icons.Filled.Mic, "صحبت") }
        }

        history.lastOrNull { it.role == "assistant" }?.let {
            Spacer(Modifier.height(16.dp))
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Text(it.text, Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun Warn(text: String) {
    Spacer(Modifier.height(10.dp))
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE4EC)),
        shape = RoundedCornerShape(16.dp)
    ) { Text(text, Modifier.padding(12.dp), color = Color(0xFF7A1038), fontSize = 13.sp) }
}

@Composable
fun HistoryScreen(app: JudyApp) {
    val msgs by app.history.items.collectAsState()
    val fmt = remember { SimpleDateFormat("HH:mm  yyyy/MM/dd", Locale.US) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("تاریخچه مکالمه", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton({ app.history.clear() }) { Icon(Icons.Filled.Delete, "پاک کردن") }
        }
        if (msgs.isEmpty()) Text("هنوز چیزی نگفتیم.", Modifier.padding(top = 24.dp))
        LazyColumn(reverseLayout = true, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(msgs.reversed()) { m ->
                val mine = m.role == "user"
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.Start else Alignment.End) {
                    Box(
                        Modifier.clip(RoundedCornerShape(18.dp))
                            .background(if (mine) MaterialTheme.colorScheme.surfaceVariant else Purple)
                            .padding(12.dp)
                    ) { Text(m.text, color = if (mine) MaterialTheme.colorScheme.onSurface else Color.White) }
                    Text(fmt.format(Date(m.time)), fontSize = 10.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(app: JudyApp) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val persianOk by app.speaker.persianOk.collectAsState()
    var s by remember { mutableStateOf(app.settings.current) }
    var voiceMenu by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    val voices = remember(persianOk) { app.speaker.persianVoices() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("تنظیمات", fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Text("کلمه بیدارباش (با ویرگول جدا کن)", fontSize = 13.sp)
        OutlinedTextField(s.wakeWords, { s = s.copy(wakeWords = it) }, Modifier.fillMaxWidth(), singleLine = true)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("حالت آنلاین (هوش مصنوعی)", Modifier.weight(1f))
            Switch(s.onlineEnabled, { s = s.copy(onlineEnabled = it) })
        }
        OutlinedTextField(
            s.apiKey, { s = s.copy(apiKey = it) }, Modifier.fillMaxWidth(), label = { Text("کلید API") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        OutlinedTextField(s.baseUrl, { s = s.copy(baseUrl = it) }, Modifier.fillMaxWidth(), label = { Text("آدرس سرویس (سازگار با OpenAI)") }, singleLine = true)
        OutlinedTextField(s.model, { s = s.copy(model = it) }, Modifier.fillMaxWidth(), label = { Text("نام مدل") }, singleLine = true)

        Text("صدا", fontWeight = FontWeight.Bold)
        Box {
            OutlinedButton({ voiceMenu = true }, enabled = voices.isNotEmpty()) {
                Text(if (voices.isEmpty()) "صدای فارسی پیدا نشد" else if (s.voiceName.isBlank()) "صدای پیش‌فرض" else s.voiceName)
            }
            DropdownMenu(voiceMenu, { voiceMenu = false }) {
                DropdownMenuItem(text = { Text("صدای پیش‌فرض") }, onClick = { s = s.copy(voiceName = ""); voiceMenu = false })
                voices.forEach { v ->
                    DropdownMenuItem(text = { Text(v.name) }, onClick = { s = s.copy(voiceName = v.name); voiceMenu = false })
                }
            }
        }
        Text("زیر و بمی (جوان‌تر = بالاتر): %.2f".format(s.pitch), fontSize = 13.sp)
        Slider(s.pitch, { s = s.copy(pitch = it) }, valueRange = 0.8f..1.6f)
        Text("سرعت: %.2f".format(s.rate), fontSize = 13.sp)
        Slider(s.rate, { s = s.copy(rate = it) }, valueRange = 0.7f..1.4f)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                app.settings.save(s); saved = true
                scope.launch { app.speaker.speak("سلام! من جودی هستم. چطور می‌تونم کمکت کنم؟") }
            }) { Text("ذخیره و تست صدا") }
            if (saved) Text("ذخیره شد ✓", Modifier.align(Alignment.CenterVertically), color = Purple)
        }

        HorizontalDivider()
        Text("مجوزها و بهینه‌سازی (برای پایداری پس‌زمینه)", fontWeight = FontWeight.Bold)
        OutlinedButton({
            ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
        }, Modifier.fillMaxWidth()) { Text("خاموش کردن بهینه‌سازی باتری برای جودی") }
        OutlinedButton({
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
        }, Modifier.fillMaxWidth()) { Text("اجازه نمایش روی سایر برنامه‌ها (برای باز کردن برنامه/آلارم از پس‌زمینه)") }
        OutlinedButton({
            try { ctx.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
            catch (_: Exception) { ctx.startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }, Modifier.fillMaxWidth()) { Text("تنظیمات TTS گوشی (نصب/انتخاب صدای فارسی)") }
        OutlinedButton({
            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
        }, Modifier.fillMaxWidth()) { Text("اطلاعات برنامه (مجوزها)") }
    }
}
