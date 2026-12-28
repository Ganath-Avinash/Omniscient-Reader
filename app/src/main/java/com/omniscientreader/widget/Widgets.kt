package com.omniscientreader.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.omniscientreader.EasyReadApp
import com.omniscientreader.MainActivity
import com.omniscientreader.ProcessTextActivity
import com.omniscientreader.R
import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Characters
import com.omniscientreader.data.db.StreakState
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.progress.StreakEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Three home screen widgets, all drawn from data already on the phone (no internet, no new permissions):
 *  - Streak: the streak, today's goal and your guide, who changes with the situation. Tap opens the app.
 *  - Word of the day: a word and its meaning. Tap opens that word in the Look up popup.
 *  - Search a word: a search box (the home screen cannot hold a real text field, so tapping it opens the Search screen with the keyboard up).
 * They are redrawn when the app's data changes (see EasyReadApp), when the system asks (every 30 minutes or so,
 * which also rolls them over to the new day), and when the phone restarts.
 */
abstract class BaseWidgetProvider : AppWidgetProvider() {
    abstract suspend fun build(context: Context): RemoteViews

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        (context.applicationContext as EasyReadApp).scope.launch(Dispatchers.IO) {
            try { manager.updateAppWidget(ids, build(context)) } finally { pending.finish() }
        }
    }
}

class StreakWidgetProvider : BaseWidgetProvider() {
    override suspend fun build(context: Context): RemoteViews = Widgets.streak(context)
}

class WordWidgetProvider : BaseWidgetProvider() {
    override suspend fun build(context: Context): RemoteViews = Widgets.word(context)
}

class SearchWidgetProvider : BaseWidgetProvider() {
    override suspend fun build(context: Context): RemoteViews = Widgets.search(context)
}

object Widgets {
    /** Redraws every placed widget. Cheap when none are placed. */
    fun updateAll(context: Context) {
        val app = context.applicationContext as EasyReadApp
        val manager = AppWidgetManager.getInstance(app)
        val streakIds = manager.getAppWidgetIds(ComponentName(app, StreakWidgetProvider::class.java))
        val wordIds = manager.getAppWidgetIds(ComponentName(app, WordWidgetProvider::class.java))
        val searchIds = manager.getAppWidgetIds(ComponentName(app, SearchWidgetProvider::class.java))
        if (streakIds.isEmpty() && wordIds.isEmpty() && searchIds.isEmpty()) return
        app.scope.launch(Dispatchers.IO) {
            if (streakIds.isNotEmpty()) manager.updateAppWidget(streakIds, streak(app))
            if (wordIds.isNotEmpty()) manager.updateAppWidget(wordIds, word(app))
            if (searchIds.isNotEmpty()) manager.updateAppWidget(searchIds, search(app))
        }
    }

    /**
     * Asks the launcher to place a widget (Android shows its own "Add to home screen" prompt).
     * Returns false when this launcher cannot do that, so the caller can say where to find the widget by hand.
     */
    fun requestPin(context: Context, provider: Class<out BaseWidgetProvider>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        return manager.requestPinAppWidget(ComponentName(context, provider), null, null)
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 1, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "home").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun openSearch(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 3, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "search").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun openWord(context: Context, word: String): PendingIntent = PendingIntent.getActivity(
        context, 2, Intent(context, ProcessTextActivity::class.java).putExtra(Intent.EXTRA_PROCESS_TEXT, word).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    suspend fun streak(context: Context): RemoteViews {
        val app = context.applicationContext as EasyReadApp
        val settings = app.settings.settings.first()
        val today = LocalDate.now()
        val log = app.db.dayLogs().byDate(today.toString())
        val streak = StreakEngine.display(app.db.streak().get() ?: StreakState(), today)
        val count = log?.wordsCount ?: 0
        val goal = log?.goal ?: settings.dailyGoal
        val guide = Characters.firstOrNull { it.id == settings.characterId } ?: Characters.first()
        val mood = WidgetLogic.mood(count, goal, streak.atRisk)
        val line = CharacterLines.pick(guide.id, WidgetLogic.moment(mood), today.toEpochDay().toInt())
        val density = context.resources.displayMetrics.density

        return RemoteViews(context.packageName, R.layout.widget_streak).apply {
            setImageViewBitmap(R.id.guide, WidgetArt.portrait(context, guide, mood, (96 * density).toInt()))
            setContentDescription(R.id.guide, when (mood) {
                Mood.RELAXED -> "${guide.name}, relaxed: today's goal is done"
                Mood.WORRIED -> "${guide.name}, worried: your streak is at risk"
                Mood.STEADY -> guide.name
            })
            setTextViewText(R.id.count, streak.current.toString())
            setTextViewText(R.id.days, "day streak")
            setTextViewText(R.id.progress_text, if (count >= goal) "Goal done: $count of $goal words" else "$count of $goal words today")
            setProgressBar(R.id.bar, goal.coerceAtLeast(1), count.coerceAtMost(goal), false)
            setTextViewText(R.id.line, line)
            setOnClickPendingIntent(R.id.root, openApp(context))
        }
    }

    /** The search box: your guide on the right (so it matches your other widgets), and a tap anywhere opens Search. */
    suspend fun search(context: Context): RemoteViews {
        val app = context.applicationContext as EasyReadApp
        val settings = app.settings.settings.first()
        val guide = Characters.firstOrNull { it.id == settings.characterId } ?: Characters.first()
        val density = context.resources.displayMetrics.density
        return RemoteViews(context.packageName, R.layout.widget_search).apply {
            setImageViewBitmap(R.id.guide, WidgetArt.portrait(context, guide, Mood.STEADY, (40 * density).toInt()))
            setOnClickPendingIntent(R.id.root, openSearch(context))
            setContentDescription(R.id.root, "Search a word")
        }
    }

    suspend fun word(context: Context): RemoteViews {
        val app = context.applicationContext as EasyReadApp
        val settings = app.settings.settings.first()
        val today = LocalDate.now()
        val entry = WidgetLogic.wordFor(today) { app.dictionary.lookup(it) is LookupResult.Found }
            ?.let { (app.dictionary.lookup(it) as? LookupResult.Found)?.entry }
        val guide = Characters.firstOrNull { it.id == settings.characterId } ?: Characters.first()
        val density = context.resources.displayMetrics.density

        return RemoteViews(context.packageName, R.layout.widget_word).apply {
            setImageViewBitmap(R.id.guide, WidgetArt.portrait(context, guide, Mood.STEADY, (64 * density).toInt()))
            if (entry != null) {
                setTextViewText(R.id.word, entry.lemma)
                setTextViewText(R.id.pos, entry.partOfSpeech)
                setTextViewText(R.id.meaning, entry.meaning)
                setOnClickPendingIntent(R.id.root, openWord(context, entry.lemma))
                setContentDescription(R.id.root, "Word of the day: ${entry.lemma}, ${entry.partOfSpeech}. ${entry.meaning}")
            } else {
                setTextViewText(R.id.word, "Easy Read")
                setTextViewText(R.id.pos, "")
                setTextViewText(R.id.meaning, "Open the app to look up a word.")
                setOnClickPendingIntent(R.id.root, openApp(context))
            }
        }
    }
}
