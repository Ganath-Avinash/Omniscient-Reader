package com.omniscientreader.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.omniscientreader.data.reminder.ReminderScheduler
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.reader.CaptureConsentActivity
import com.omniscientreader.reader.PanelReaderService
import com.omniscientreader.reader.ReaderSetup
import com.omniscientreader.reader.SetupStep
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Ink

/** Set up, start and adjust the floating bubble that reads manga and webtoon panels in other apps. */
@Composable
fun PanelReaderScreen(settings: AppSettings, onChange: (AppSettings) -> Unit, onOpenGuide: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val running by PanelReaderService.isRunning.collectAsState()
    var overlayOk by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var notifyOk by remember { mutableStateOf(ReminderScheduler.canNotify(context)) }
    // Permissions are changed on Android's own screens, so look again every time the reader comes back.
    LifecycleResumeEffect(Unit) {
        overlayOk = Settings.canDrawOverlays(context); notifyOk = ReminderScheduler.canNotify(context)
        onPauseOrDispose { }
    }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifyOk = it }
    val step = ReaderSetup.next(Build.VERSION.SDK_INT, overlayOk, notifyOk)

    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            BackButton(onBack)
            Text("Panel Reader", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
            Text("A floating bubble for reading manga and webtoons in other apps. Tap it, then drag a box over the text, or tap one word.", fontSize = 16.sp)

            if (step == SetupStep.UNSUPPORTED) {
                PanelCard(Modifier.fillMaxWidth()) { Text("Panel Reader needs Android 10 or newer.", Modifier.padding(16.dp), fontSize = 16.sp) }
            } else {
                StepCard("1. Show over other apps", "Lets the bubble float above your reading app. Find Easy Read in the list and switch it on.", overlayOk, "Allow") {
                    val page = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    runCatching { context.startActivity(page) }
                        .onFailure { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) }
                }
                StepCard("2. Notifications (optional)", "Gives you buttons to bring back a hidden bubble or turn it off.", notifyOk, "Allow") {
                    if (Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                PanelCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (running) "The bubble is on" else "3. Start reading", fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text(
                            if (running) "Open your reading app and tap the bubble. Hold it to hide it."
                            else "Android will ask to record or cast your screen. Easy Read only takes a still picture when you tap the bubble. It is never saved or sent, and the text is read on your phone.",
                            fontSize = 15.sp,
                        )
                        BigButton(if (running) "Turn off" else "Start reading", enabled = running || overlayOk) {
                            if (running) context.startService(PanelReaderService.actionIntent(context, PanelReaderService.ACTION_STOP))
                            else context.startActivity(CaptureConsentActivity.intent(context))
                        }
                    }
                }
                PanelCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Bubble", fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Options("Size", listOf(48 to "Small", 56 to "Medium", 68 to "Large"), settings.bubbleSize) { onChange(settings.copy(bubbleSize = it)) }
                        Options("When idle", listOf(0.35f to "Faint", 0.6f to "Soft", 1f to "Solid"), settings.bubbleOpacity) { onChange(settings.copy(bubbleOpacity = it)) }
                        Options("Side", listOf(false to "Left", true to "Right"), settings.bubbleOnRight) { onChange(settings.copy(bubbleOnRight = it)) }
                    }
                }
                PanelCard(Modifier.fillMaxWidth().then(Modifier.pressable(Role.Button, onOpenGuide))) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("How to use Panel Reader", fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("Steps, fixes and what happens to your screen picture", fontSize = 15.sp)
                        }
                        AppIcon(IconKind.ChevronRight, size = 22.dp)
                    }
                }
                if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
                    BigButton("Reading test (test build only)", enabled = true) {
                        context.startActivity(Intent().setClassName(context, "com.omniscientreader.debug.ReadingTestActivity"))
                    }
                }
                Text("Tip: add the Easy Read tile to your quick settings to start the bubble from any app. Some apps block screenshots, and the bubble will tell you when that happens.", fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun StepCard(title: String, body: String, done: Boolean, action: String, onClick: () -> Unit) {
    PanelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                if (done) { AppIcon(IconKind.Check, size = 22.dp); Spacer(Modifier.width(4.dp)); Text("Done", fontWeight = FontWeight.Bold) }
            }
            Text(body, fontSize = 15.sp)
            if (!done) BigButton(action, enabled = true, onClick = onClick)
        }
    }
}

@Composable
private fun BigButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    PanelCard(
        Modifier.fillMaxWidth().then(if (enabled) Modifier.pressable(Role.Button, onClick) else Modifier),
        fill = if (enabled) Ink.Accent else Ink.Panel, shadowOffset = if (enabled) 3.dp else 0.dp,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(8.dp), contentAlignment = Alignment.Center) {
            Text(if (enabled) label else "$label (do step 1 first)", fontSize = 18.sp, fontWeight = FontWeight.Black, color = if (enabled) Color(0xFF1A1A1A) else Ink.Black)
        }
    }
}

@Composable
private fun <T> Options(title: String, options: List<Pair<T, String>>, current: T, onPick: (T) -> Unit) {
    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            ChoiceChip(label, selected = current == value, description = "$title: $label", modifier = Modifier.weight(1f), fontSize = 15.sp) { onPick(value) }
        }
    }
}
