package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.heading
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.omniscientreader.data.reminder.ReminderScheduler
import com.omniscientreader.data.reminder.ReminderTimes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.data.availableCharacters
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Ink
import com.omniscientreader.widget.SearchWidgetProvider
import com.omniscientreader.widget.StreakWidgetProvider
import com.omniscientreader.widget.WordWidgetProvider
import com.omniscientreader.widget.Widgets
import android.widget.Toast

/** Beta-only buttons, passed in so release builds simply do not show them. */
class TestingActions(val onAddWord: () -> Unit, val onClear: () -> Unit, val onAddCoins: () -> Unit)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenReader: () -> Unit,
    onOpenLicences: () -> Unit,
    unlockedIds: List<String> = emptyList(),   // shop items bought, used to show purchased guides
    testing: TestingActions? = null,      // only given in debug builds
) {
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onChange(settings.copy(reminderEnabled = true))
    }
    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("Settings", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Daily goal", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("Words to save each day. A change starts tomorrow.", fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(1, 3, 5, 10).forEach { g ->
                            ChoiceChip("$g", selected = settings.dailyGoal == g, description = "Goal $g words a day", Modifier.weight(1f)) { onChange(settings.copy(dailyGoal = g)) }
                        }
                    }
                }
            }

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your guide", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableCharacters(unlockedIds).forEach { c ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                PanelCard(
                                    Modifier.fillMaxWidth().aspectRatio(0.8f)
                                        .semantics { contentDescription = "Choose ${c.name}"; role = Role.RadioButton; selected = settings.characterId == c.id }
                                        .clickable { onChange(settings.copy(characterId = c.id)) },
                                    shadow = if (settings.characterId == c.id) Ink.Accent else Ink.Shadow,
                                    shadowOffset = if (settings.characterId == c.id) 6.dp else 0.dp,
                                    border = if (settings.characterId == c.id) 3.dp else 1.5.dp,
                                ) { CharacterAvatar(c, Modifier.fillMaxSize()) }
                                Text(c.name.substringBefore(' '), fontSize = 13.sp, fontWeight = if (settings.characterId == c.id) FontWeight.Black else FontWeight.Normal, maxLines = 1)
                            }
                        }
                    }
                }
            }

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Daily reminder", fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("Your guide nudges you if today's goal isn't done.", fontSize = 14.sp)
                        }
                        AccentSwitch(settings.reminderEnabled, onCheckedChange = { on ->
                            if (!on) onChange(settings.copy(reminderEnabled = false))
                            else if (ReminderScheduler.canNotify(context)) onChange(settings.copy(reminderEnabled = true))
                            else if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        })
                    }
                    if (settings.reminderEnabled) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReminderTimes.hours.forEach { h ->
                                ChoiceChip(ReminderTimes.label(h), settings.reminderHour == h, "Remind me at ${ReminderTimes.label(h)}", Modifier.weight(1f), fontSize = 14.sp) {
                                    onChange(settings.copy(reminderHour = h))
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Opening scene", fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("Your guide says hello when the app opens.", fontSize = 14.sp)
                        }
                        AccentSwitch(settings.openingScene, onCheckedChange = { onChange(settings.copy(openingScene = it)) })
                    }
                }
            }

            val widgetContext = LocalContext.current
            fun pin(provider: Class<out com.omniscientreader.widget.BaseWidgetProvider>) {
                if (!Widgets.requestPin(widgetContext, provider))
                    Toast.makeText(widgetContext, "Your launcher can't add it from here. Touch and hold the home screen, tap Widgets, then find Easy Read.", Toast.LENGTH_LONG).show()
            }
            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Home screen widgets", fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
                    Text("Your streak, a new word each day, and a search box, right on your home screen", fontSize = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { pin(StreakWidgetProvider::class.java) }, verticalAlignment = Alignment.CenterVertically) {
                        Text("Add the Streak widget", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        AppIcon(IconKind.ChevronRight, size = 22.dp)
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { pin(WordWidgetProvider::class.java) }, verticalAlignment = Alignment.CenterVertically) {
                        Text("Add the Word of the day widget", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        AppIcon(IconKind.ChevronRight, size = 22.dp)
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { pin(SearchWidgetProvider::class.java) }, verticalAlignment = Alignment.CenterVertically) {
                        Text("Add the Search widget", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        AppIcon(IconKind.ChevronRight, size = 22.dp)
                    }
                }
            }

            PanelCard(Modifier.fillMaxWidth().pressable(Role.Button, onOpenReader)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Panel Reader", fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("Read manga and webtoon panels in other apps", fontSize = 15.sp)
                    }
                    AppIcon(IconKind.ChevronRight, size = 22.dp)
                }
            }

            PanelCard(Modifier.fillMaxWidth().clickable(onClick = onOpenAppearance)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Appearance and motion", fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("Theme, text size, reduced motion", fontSize = 15.sp)
                    }
                    AppIcon(IconKind.ChevronRight, size = 22.dp)
                }
            }

            PanelCard(Modifier.fillMaxWidth().clickable(onClick = onOpenLicences)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("About and licences", fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("Where the word meanings come from", fontSize = 15.sp)
                    }
                    AppIcon(IconKind.ChevronRight, size = 22.dp)
                }
            }

            if (testing != null) {
                PanelCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Testing (beta)", fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("Only in test builds. Lets you see the dashboard and streak without Chrome.", fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ChoiceChip("Add a test word", selected = false, description = "Add a test word", Modifier.weight(1f), fontSize = 14.sp, onClick = testing.onAddWord)
                            ChoiceChip("Clear progress", selected = false, description = "Clear all words and progress", Modifier.weight(1f), fontSize = 14.sp, onClick = testing.onClear)
                        }
                        ChoiceChip("Add 500 coins", selected = false, description = "Add 500 test coins", Modifier.fillMaxWidth(), fontSize = 14.sp, onClick = testing.onAddCoins)
                    }
                }
            }
        }
    }
}
