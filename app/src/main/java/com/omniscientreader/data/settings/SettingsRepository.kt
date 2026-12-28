package com.omniscientreader.data.settings

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.omniscientreader.data.shop.PaperStyle
import com.omniscientreader.ui.theme.Accent
import com.omniscientreader.ui.theme.TextSizes
import com.omniscientreader.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppSettings(
    val theme: ThemeMode = ThemeMode.LIGHT,
    val accent: Accent = Accent.ORANGE,
    val textScale: Float = 1f,          // one of TextSizes.levels (100%, 115%, 130%), multiplies the system font size
    val reducedMotion: Boolean = false,
    val haptics: Boolean = true,
    val dailyGoal: Int = 3,             // 1, 3, 5 or 10 words; a change applies from tomorrow
    val characterId: String = "sora",
    val paperStyle: PaperStyle = PaperStyle.CLASSIC,   // Look up popup paper; the others are bought in the shop
    val reminderEnabled: Boolean = false,   // daily notification; needs the notification permission on Android 13+
    val reminderHour: Int = 19,             // one of ReminderTimes.hours
    val openingScene: Boolean = true,       // short guide greeting each time the app opens
    val milestonesSeen: Set<String> = emptySet(),   // milestone ids already celebrated
    val bubbleSize: Int = 56,               // Panel Reader bubble, in dp
    val bubbleOpacity: Float = 0.6f,        // how visible the bubble is when idle
    val bubbleOnRight: Boolean = true,      // also changes when the bubble is dragged to the other edge
    val onboarded: Boolean = false,     // true once the reader has picked a buddy and a goal
    val recentSearches: List<String> = emptyList(),   // newest first; changed only by addRecentSearch / clearRecentSearches
)

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val textScale = floatPreferencesKey("text_scale")
        val reducedMotion = booleanPreferencesKey("reduced_motion")
        val haptics = booleanPreferencesKey("haptics")
        val dailyGoal = intPreferencesKey("daily_goal")
        val characterId = stringPreferencesKey("character_id")
        val onboarded = booleanPreferencesKey("onboarded")
        val paperStyle = stringPreferencesKey("paper_style")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderHour = intPreferencesKey("reminder_hour")
        val openingScene = booleanPreferencesKey("opening_scene")
        val bubbleSize = intPreferencesKey("bubble_size")
        val bubbleOpacity = floatPreferencesKey("bubble_opacity")
        val bubbleOnRight = booleanPreferencesKey("bubble_on_right")
        val milestonesSeen = stringSetPreferencesKey("milestones_seen")
        val recentSearches = stringPreferencesKey("recent_searches")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            theme = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT,
            accent = p[K.accent]?.let { runCatching { Accent.valueOf(it) }.getOrNull() } ?: Accent.ORANGE,
            textScale = TextSizes.snap(p[K.textScale] ?: 1f),
            reducedMotion = p[K.reducedMotion] ?: false,
            haptics = p[K.haptics] ?: true,
            dailyGoal = p[K.dailyGoal] ?: 3,
            characterId = p[K.characterId] ?: "sora",
            reminderEnabled = p[K.reminderEnabled] ?: false,
            reminderHour = p[K.reminderHour] ?: 19,
            openingScene = p[K.openingScene] ?: true,
            milestonesSeen = p[K.milestonesSeen] ?: emptySet(),
            bubbleSize = p[K.bubbleSize] ?: 56,
            bubbleOpacity = p[K.bubbleOpacity] ?: 0.6f,
            bubbleOnRight = p[K.bubbleOnRight] ?: true,
            onboarded = p[K.onboarded] ?: false,
            recentSearches = RecentSearches.parse(p[K.recentSearches]),
            paperStyle = p[K.paperStyle]?.let { runCatching { PaperStyle.valueOf(it) }.getOrNull() } ?: PaperStyle.CLASSIC,
        )
    }

    suspend fun update(s: AppSettings) {
        context.dataStore.edit { p ->
            p[K.theme] = s.theme.name
            p[K.accent] = s.accent.name
            p[K.textScale] = TextSizes.snap(s.textScale)
            p[K.reducedMotion] = s.reducedMotion
            p[K.haptics] = s.haptics
            p[K.dailyGoal] = s.dailyGoal
            p[K.characterId] = s.characterId
            p[K.onboarded] = s.onboarded
            p[K.paperStyle] = s.paperStyle.name
            p[K.reminderEnabled] = s.reminderEnabled
            p[K.reminderHour] = s.reminderHour
            p[K.openingScene] = s.openingScene
            p[K.milestonesSeen] = s.milestonesSeen
            p[K.bubbleSize] = s.bubbleSize
            p[K.bubbleOpacity] = s.bubbleOpacity
            p[K.bubbleOnRight] = s.bubbleOnRight
        }
    }

    /** Recent searches have their own writers (not [update]) so a screen holding an older copy of the settings can never wipe them. */
    suspend fun addRecentSearch(word: String) {
        context.dataStore.edit { p -> p[K.recentSearches] = RecentSearches.serialize(RecentSearches.add(RecentSearches.parse(p[K.recentSearches]), word)) }
    }
    suspend fun clearRecentSearches() { context.dataStore.edit { it.remove(K.recentSearches) } }

    /** Only touches one value, so the bubble can never overwrite a setting changed in the app at the same time. */
    suspend fun setBubbleSide(right: Boolean) { context.dataStore.edit { it[K.bubbleOnRight] = right } }
}
