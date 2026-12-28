package com.omniscientreader

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import android.content.pm.ApplicationInfo
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.omniscientreader.data.db.Sighting
import com.omniscientreader.data.db.Word
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.data.reminder.ReminderScheduler
import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Moment
import com.omniscientreader.data.Characters
import com.omniscientreader.data.progress.StreakEngine
import com.omniscientreader.data.db.StreakState
import com.omniscientreader.ui.components.rememberLineSpeaker
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.omniscientreader.ui.components.AppIcon
import com.omniscientreader.ui.components.IconKind
import com.omniscientreader.ui.screens.*
import com.omniscientreader.ui.theme.LocalMotionPolicy
import com.omniscientreader.ui.theme.AppTheme
import com.omniscientreader.ui.theme.Ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private var openRoute by mutableStateOf<String?>(null)     // a screen another part of the app asked us to show

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRoute = intent.getStringExtra(EXTRA_OPEN)
    }

    companion object { const val EXTRA_OPEN = "open" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openRoute = intent.getStringExtra(EXTRA_OPEN)
        val app = application as EasyReadApp
        val repo = app.settings
        setContent {
            // null until the saved settings have loaded, so a returning reader never sees the picker flash by.
            val loaded by repo.settings.collectAsState(initial = null)
            val settings = loaded
            if (settings != null) {
                val scope = rememberCoroutineScope()
                AppTheme(settings.theme, settings.accent, settings.textScale, settings.reducedMotion) {
                    Shell(app, settings, openRoute, onOpened = { openRoute = null }, onChange = { scope.launch { repo.update(it) } })
                }
            }
        }
    }
}

private data class Tab(val route: String, val icon: IconKind, val label: String)
private val Tabs = listOf(Tab("home", IconKind.Home, "Home"), Tab("words", IconKind.Book, "Words"), Tab("streak", IconKind.Flame, "Streak"), Tab("shop", IconKind.Bag, "Shop"), Tab("settings", IconKind.Gear, "Settings"))

@Composable
private fun Shell(app: EasyReadApp, settings: AppSettings, openRoute: String?, onOpened: () -> Unit, onChange: (AppSettings) -> Unit) {
    val nav = rememberNavController()
    val start = remember { if (settings.onboarded) "home" else "picker" }
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val testing = if (!debuggable) null else TestingActions(
        onAddWord = {
            scope.launch(Dispatchers.IO) {
                val samples = listOf("luminous", "ephemeral", "resilient", "candid", "serendipity", "twilight", "lantern", "mist", "gloom", "wisdom")
                val sample = samples.firstOrNull { app.db.words().byLemma(it) == null } ?: return@launch
                val e = (app.dictionary.lookup(sample) as? LookupResult.Found)?.entry ?: return@launch
                val now = System.currentTimeMillis()
                val id = app.db.words().insert(Word(lemma = e.lemma, partOfSpeech = e.partOfSpeech, meaning = e.meaning, savedAt = now))
                if (id > 0) {
                    app.db.words().insertSighting(Sighting(wordId = id, sentence = sample, source = "test", seenAt = now))
                    app.progress.recordNewWord(LocalDate.now(), settings.dailyGoal)
                }
            }
        },
        onClear = { scope.launch(Dispatchers.IO) { app.progress.clearAll() }; onChange(settings.copy(milestonesSeen = emptySet())) },
        onAddCoins = { scope.launch(Dispatchers.IO) { app.progress.addTestCoins(500) } },
    )

    val unlocked by app.db.unlocks().observeIds().collectAsState(emptyList())

    // Keep the daily reminder alarm in step with the settings.
    LaunchedEffect(settings.reminderEnabled, settings.reminderHour) {
        if (settings.reminderEnabled) ReminderScheduler.schedule(context, settings.reminderHour) else ReminderScheduler.cancel(context)
    }

    // Opening scene: once per app start, only for returning readers, and only if it is turned on.
    var showOpening by rememberSaveable { mutableStateOf(settings.onboarded && settings.openingScene && openRoute == null) }
    val speakLine = rememberLineSpeaker(settings.characterId)

    fun goTab(r: String) = nav.navigate(r) {
        popUpTo("home") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    if (showOpening) {
        val guide = Characters.firstOrNull { it.id == settings.characterId } ?: Characters.first()
        val streakNow by app.db.streak().observe().collectAsState(null)
        OpeningScene(
            guide, CharacterLines.pick(guide.id, Moment.GREETING, LocalDate.now().toEpochDay().toInt()),
            StreakEngine.display(streakNow ?: StreakState(), LocalDate.now()).current, onSpeak = speakLine, onDone = { showOpening = false },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        // Screen changes slide and fade; with Reduced motion (the app's switch or the phone's) they are instant.
        val reduced = LocalMotionPolicy.current.reduced
        NavHost(
            nav, startDestination = start, modifier = Modifier.weight(1f),
            enterTransition = { if (reduced) EnterTransition.None else fadeIn(tween(200)) + slideInHorizontally(tween(240)) { it / 14 } },
            exitTransition = { if (reduced) ExitTransition.None else fadeOut(tween(120)) },
            popEnterTransition = { if (reduced) EnterTransition.None else fadeIn(tween(200)) + slideInHorizontally(tween(240)) { -it / 14 } },
            popExitTransition = { if (reduced) ExitTransition.None else fadeOut(tween(120)) },
        ) {
            composable("picker") {
                PickerScreen(
                    onStart = { id, goal ->
                        onChange(settings.copy(characterId = id, dailyGoal = goal, onboarded = true))
                        nav.navigate("home") { popUpTo("picker") { inclusive = true } }
                    },
                    onGallery = { nav.navigate("gallery") },
                )
            }
            composable("home") { DashboardScreen(app, settings, onSettings = onChange, onOpenLevels = { nav.navigate("levels") }, onOpenShop = { goTab("shop") }, onOpenReader = { nav.navigate("reader") }, onOpenSearch = { nav.navigate("search") }) }
            composable("search") { SearchScreen(app, settings, onBack = { nav.popBackStack() }) }
            composable("reader") { PanelReaderScreen(settings, onChange, onOpenGuide = { nav.navigate("howto") }, onBack = { nav.popBackStack() }) }
            composable("howto") { HowToUseScreen(onBack = { nav.popBackStack() }) }
            composable("levels") { LevelsScreen(app, onBack = { nav.popBackStack() }) }
            composable("shop") { ShopScreen(app, settings, onChange) }
            composable("words") { WordsScreen(app, settings, onOpenSearch = { nav.navigate("search") }) }
            composable("streak") { StreakScreen(app) }
            composable("settings") { SettingsScreen(settings, onChange, unlockedIds = unlocked, onOpenReader = { nav.navigate("reader") }, onOpenAppearance = { nav.navigate("gallery") }, onOpenLicences = { nav.navigate("licenses") }, testing = testing) }
            composable("licenses") { LicensesScreen(onBack = { nav.popBackStack() }) }
            composable("gallery") { GalleryScreen(settings, onChange = onChange, onBack = { nav.popBackStack() }) }
        }
        LaunchedEffect(openRoute, route) {
            if (openRoute != null && route != null) {          // wait until the first screen is in place
                if (settings.onboarded && route != openRoute) nav.navigate(openRoute) { launchSingleTop = true }
                onOpened()
            }
        }
        if (Tabs.any { it.route == route }) {
            Row(
                Modifier.fillMaxWidth().background(Ink.Panel).navigationBarsPadding().height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tabs.forEach { t ->
                    val selected = t.route == route
                    Column(
                        Modifier.weight(1f).fillMaxHeight().semantics { this.selected = selected; contentDescription = t.label }.clickable(role = Role.Tab) { if (!selected) goTab(t.route) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        AppIcon(t.icon, size = 24.dp, tint = if (selected) Ink.AccentText else Ink.Black, fill = if (selected) Ink.Accent else Ink.Faint)
                        Text(t.label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Black else FontWeight.Normal,
                            color = if (selected) Ink.AccentText else Ink.Black)
                    }
                }
            }
        }
    }
}
