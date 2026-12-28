package com.omniscientreader

import android.app.Application
import com.omniscientreader.data.db.AppDb
import com.omniscientreader.data.SpeechEngine
import com.omniscientreader.data.WordSaver
import com.omniscientreader.data.dictionary.LookupEngine
import com.omniscientreader.data.progress.ProgressRepository
import com.omniscientreader.data.shop.ShopRepository
import com.omniscientreader.data.dictionary.SqliteDictionary
import com.omniscientreader.data.settings.SettingsRepository
import com.omniscientreader.widget.Widgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Tiny hand-rolled dependency container. Hilt from the plan is deliberately skipped for now:
 * with only a database and a settings store it adds build risk and no benefit yet.
 * Both are created lazily, so nothing touches disk until a screen needs it.
 */
class EasyReadApp : Application() {
    /** For work that must finish even if the screen that started it closes, such as saving a word. */
    val scope = kotlinx.coroutines.MainScope()
    val settings by lazy { SettingsRepository(this) }
    val db by lazy { AppDb.create(this) }
    // Created in onCreate (below) so the voice is ready, and warmed up, before the first tap on a speaker button.
    lateinit var speech: SpeechEngine
        private set
    val progress by lazy { ProgressRepository(db) }
    val words by lazy { WordSaver(db.words(), progress, settings) }
    val shop by lazy { ShopRepository(db) }
    private val dictionarySource by lazy { SqliteDictionary(this) }
    val dictionary by lazy { LookupEngine(dictionarySource) }

    override fun onCreate() {
        super.onCreate()
        speech = SpeechEngine(this)
        // The dictionary is a ~10 MB file copied out of the APK once. Do it now, off the main thread.
        Thread {
            getDatabasePath("dictionary-v1.db").delete()      // the old starter dictionary
            runCatching { dictionarySource.warmUp() }
        }.start()
        // Keep the home screen widgets in step with the data: a saved word, a new streak, a changed guide or goal.
        scope.launch(Dispatchers.IO) {
            combine(db.words().observeTotal(), db.streak().observe(), settings.settings) { _, _, _ -> }.collect { Widgets.updateAll(this@EasyReadApp) }
        }
    }
}
