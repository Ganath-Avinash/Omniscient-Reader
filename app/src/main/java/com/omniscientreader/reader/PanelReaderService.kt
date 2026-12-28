package com.omniscientreader.reader

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.window.OnBackInvokedDispatcher
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
import com.omniscientreader.EasyReadApp
import com.omniscientreader.R
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.settings.AppSettings
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

/**
 * Keeps the floating bubble and the screen capture session alive while the reader is in another app.
 * Tap the bubble: one still frame is taken, frozen on screen, and the reader drags a box over the text.
 * Frames stay in memory, are recycled when the selection closes, and are never written to storage.
 * The text in the box is read on the phone (PanelTextReader), looked up, and shown in an AnswerCard beside the box.
 */
class PanelReaderService : Service() {
    private val scope = MainScope()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var settings = AppSettings()

    private var projection: MediaProjection? = null
    private var grabber: FrameGrabber? = null

    private var bubble: BubbleView? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private var screen = Point()
    private var hidden = false
    private var busy = false
    private val fade = Runnable { bubble?.animate()?.alpha(settings.bubbleOpacity)?.setDuration(if (reduced()) 0 else 300)?.start() }

    private var overlay: FrameLayout? = null
    private var hintView: TextView? = null
    private var frame: Bitmap? = null
    private var card: AnswerCard? = null
    private var reading: Job? = null
    private var reader: PanelTextReader? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        scope.launch { (application as EasyReadApp).settings.settings.collect { applySettings(it) } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent)
            ACTION_SHOW -> if (projection != null) { hidden = false; showBubble() } else stopSelf()
            else -> stopSelf()
        }
        return START_NOT_STICKY      // the capture approval dies with the process, so a silent restart would be useless
    }

    // ---- session ----

    private fun start(intent: Intent) {
        // Android insists on this order: foreground first, then the capture session.
        ServiceCompat.startForeground(this, NOTE_RUNNING, runningNotification(),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0)
        val data = IntentCompat.getParcelableExtra(intent, EXTRA_DATA, Intent::class.java)
        if (data == null || !Settings.canDrawOverlays(this)) { stopSelf(); return }
        closeSession()
        try {
            val session = getSystemService(MediaProjectionManager::class.java).getMediaProjection(intent.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED), data)
                ?: error("No capture session")
            projection = session
            session.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { if (projection === session) sessionEnded() }
            }, main)
            screen = screenSize()
            warmReader()
            grabber = FrameGrabber(session, screen.x, screen.y, resources.configuration.densityDpi)
        } catch (e: Exception) {
            Log.w(TAG, "could not start the capture session", e)
            say("Panel Reader couldn't start. Please try again.")
            stopSelf()
            return
        }
        getSystemService(NotificationManager::class.java).cancel(NOTE_PAUSED)
        running.value = true
        hidden = false
        showBubble()
    }

    /** Android ended the capture (the reader stopped it, or the phone locked on newer versions). Offer a one-tap way back. */
    private fun sessionEnded() {
        val open = PendingIntent.getActivity(this, 1, CaptureConsentActivity.intent(this), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val note = NotificationCompat.Builder(this, channel())
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("Panel Reader paused")
            .setContentText("Tap to turn the bubble back on.").setContentIntent(open).setAutoCancel(true).build()
        runCatching { getSystemService(NotificationManager::class.java).notify(NOTE_PAUSED, note) }
        stopSelf()
    }

    /** Loads the reading model in the background while the reader is still finding their page. */
    private fun warmReader() {
        if (reader != null) return
        val dictionary = (application as EasyReadApp).dictionary
        val fresh = PanelTextReader { dictionary.lookup(it) is LookupResult.Found }
        reader = fresh
        scope.launch { runCatching { fresh.warmUp() }.onFailure { Log.w(TAG, "warm-up failed, the first panel will be slower", it) } }
    }

    private fun closeSession() {
        closeOverlay()
        grabber?.release(); grabber = null
        val old = projection; projection = null       // cleared first, so our own stop() is not mistaken for Android's
        runCatching { old?.stop() }
    }

    override fun onDestroy() {
        running.value = false
        main.removeCallbacksAndMessages(null)
        val busyReading = reading
        closeSession()
        removeBubble()
        scope.cancel()
        reader?.let { r -> if (busyReading?.isCompleted == false) busyReading.invokeOnCompletion { r.close() } else r.close() }
        reader = null
        super.onDestroy()
    }

    /** The phone is short of memory: let go of the frozen picture, which is the only big thing held here. */
    @Suppress("DEPRECATION")       // no longer sent on Android 14+, still useful before that
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level == TRIM_MEMORY_RUNNING_CRITICAL && overlay != null) {
            closeOverlay(); say("Your phone is low on memory, so I closed the picture. Tap the bubble to try again.")
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (projection == null) return
        val now = screenSize()
        if (now == screen) return
        closeOverlay()                                 // the frozen picture no longer matches the screen
        val y = BubbleMath.afterRotation(if (bubble != null) bubbleParams.y else 0, screen.y, now.y)
        screen = now
        if (bubble != null) place(settings.bubbleOnRight, y)
    }

    // ---- bubble ----

    private fun applySettings(s: AppSettings) {
        val old = settings
        settings = s
        val b = bubble ?: return
        b.accent = ReaderUi(this, s).accent
        if (old.bubbleSize != s.bubbleSize || old.bubbleOnRight != s.bubbleOnRight) {
            bubbleParams.width = dp(s.bubbleSize); bubbleParams.height = dp(s.bubbleSize)
            place(s.bubbleOnRight, bubbleParams.y)
        }
        wake()
    }

    private fun showBubble() {
        if (bubble != null) { bubble?.visibility = View.VISIBLE; wake(); return }
        val size = dp(settings.bubbleSize)
        bubbleParams = overlayParams(size, size, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE).apply {
            x = BubbleMath.edgeX(settings.bubbleOnRight, size, screen.x, dp(4)); y = screen.y * 2 / 5
        }
        val view = BubbleView(this).apply {
            accent = ReaderUi(this@PanelReaderService, settings).accent
            contentDescription = "Easy Read. Tap to read a panel, hold to hide"
            setOnClickListener { capture() }
            setOnLongClickListener { hideBubble(); true }
        }
        dragToMove(view)
        try { wm.addView(view, bubbleParams); bubble = view; wake() }
        catch (e: Exception) { Log.w(TAG, "overlay refused", e); say("Allow Easy Read to display over other apps, then try again."); stopSelf() }
    }

    private fun removeBubble() { bubble?.let { runCatching { wm.removeView(it) } }; bubble = null }

    private fun hideBubble() {
        hidden = true
        bubble?.visibility = View.GONE
        say("Bubble hidden. Bring it back from the Easy Read notification.")
    }

    @SuppressLint("ClickableViewAccessibility")       // clicks and long clicks go through performClick/performLongClick
    private fun dragToMove(view: BubbleView) {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0
        var moved = false; var held = false
        val hold = Runnable { held = true; view.performLongClick() }
        view.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = bubbleParams.x; startY = bubbleParams.y
                    moved = false; held = false
                    wake()
                    main.postDelayed(hold, 650)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX; val dy = e.rawY - downY
                    if (!moved && (abs(dx) > slop || abs(dy) > slop)) { moved = true; main.removeCallbacks(hold) }
                    if (moved && !held) { bubbleParams.x = startX + dx.toInt(); bubbleParams.y = startY + dy.toInt(); moveBubble() }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    main.removeCallbacks(hold)
                    if (moved) {
                        val right = BubbleMath.isRightSide(bubbleParams.x, bubbleParams.width, screen.x)
                        place(right, bubbleParams.y)
                        if (right != settings.bubbleOnRight) {
                            settings = settings.copy(bubbleOnRight = right)
                            scope.launch { (application as EasyReadApp).settings.setBubbleSide(right) }
                        }
                    } else if (!held && e.actionMasked == MotionEvent.ACTION_UP) view.performClick()
                }
            }
            true
        }
    }

    /** Snaps to an edge, away from the status bar and the gesture area. */
    private fun place(right: Boolean, wantedY: Int) {
        bubbleParams.y = BubbleMath.clampY(wantedY, bubbleParams.height, screen.y, dp(48), dp(72))
        val target = BubbleMath.edgeX(right, bubbleParams.width, screen.x, dp(4))
        if (reduced()) { bubbleParams.x = target; moveBubble(); return }
        ValueAnimator.ofInt(bubbleParams.x, target).apply {
            duration = 180
            addUpdateListener { bubbleParams.x = it.animatedValue as Int; moveBubble() }
            start()
        }
    }

    private fun moveBubble() { bubble?.let { runCatching { wm.updateViewLayout(it, bubbleParams) } } }

    private fun wake() {
        main.removeCallbacks(fade)
        bubble?.animate()?.cancel()
        bubble?.alpha = 1f
        main.postDelayed(fade, 2500)
    }

    // ---- capture and selection ----

    private fun capture() {
        val g = grabber ?: return
        if (busy || overlay != null) return
        busy = true
        screen = screenSize()
        bubble?.visibility = View.GONE                 // so the bubble is not in the picture
        main.postDelayed({
            g.grab(screen.x, screen.y) { result ->
                busy = false
                if (projection == null) { (result as? Grab.Frame)?.bitmap?.recycle(); return@grab }
                val now = screenSize()
                if (result is Grab.Frame && (now.x != result.bitmap.width || now.y != result.bitmap.height)) {
                    result.bitmap.recycle(); restoreBubble(); say("The screen turned while I was looking. Tap the bubble again.")
                    return@grab
                }
                when (result) {
                    is Grab.Frame -> openSelection(result.bitmap)
                    Grab.Blocked -> { restoreBubble(); say("This app doesn't allow screenshots, so I can't read it here.") }
                    Grab.Failed -> { restoreBubble(); say("I couldn't see the screen that time. Tap the bubble again.") }
                }
            }
        }, 120)
    }

    private fun restoreBubble() { if (!hidden) { bubble?.visibility = View.VISIBLE; wake() } }

    private fun openSelection(bitmap: Bitmap) {
        frame = bitmap
        val ui = ReaderUi(this, settings)
        val root = object : FrameLayout(this) {
            override fun dispatchKeyEvent(e: KeyEvent): Boolean {
                if (e.keyCode == KeyEvent.KEYCODE_BACK) { if (e.action == KeyEvent.ACTION_UP) goBack(); return true }
                return super.dispatchKeyEvent(e)
            }
        }
        val hint = ui.text(HINT, 18f, bold = true).apply {
            background = ui.card(ui.panel); setPadding(dp(16), dp(10), dp(16), dp(10)); gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        val buttons = LinearLayout(this)
        lateinit var select: SelectionView
        fun ask(region: PxBox, tap: Point?) {
            hint.text = "Reading\u2026"; buttons.visibility = View.GONE
            if (settings.haptics) select.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            answer(root, ui, bitmap, region, tap, select) {
                card?.let { root.removeView(it) }; card = null
                hint.text = HINT; hint.visibility = View.VISIBLE; buttons.visibility = View.VISIBLE; select.again()
            }
            hint.visibility = View.VISIBLE
        }
        select = SelectionView(this, bitmap, ui.accent,
            onTap = { x, y -> ask(TapMath.region(x, y, screen.x * 2 / 5, dp(90), bitmap.width, bitmap.height), Point(x, y)) },
            onTooSmall = { hint.text = "Too small. Drag a bigger box" },
            onSelected = { box -> ask(box, null) })
        root.addView(select, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(hint, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { setMargins(dp(16), dp(56), dp(16), 0) })
        buttons.addView(ui.button("Read all") { PxBox(0, 0, bitmap.width, bitmap.height).let { select.mark(it); ask(it, null) } }.apply { contentDescription = "Read all the text on the screen" })
        buttons.addView(ui.button("Close") { closeOverlay() }, LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT).apply { marginStart = dp(12) })
        root.addView(buttons, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(64) })
        hintView = hint

        val params = overlayParams(screen.x, screen.y, 0)
        try { wm.addView(root, params) } catch (e: Exception) {
            Log.w(TAG, "selection overlay refused", e)
            frame = null; bitmap.recycle(); restoreBubble()
            if (!Settings.canDrawOverlays(this)) { say("Allow Easy Read to display over other apps, then try again."); stopSelf() }
            return
        }
        overlay = root
        // Newer Android sends the back gesture here instead of as a key press.
        if (Build.VERSION.SDK_INT >= 33) root.findOnBackInvokedDispatcher()
            ?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { goBack() }
    }

    private fun goBack() { if (card?.back() != true) closeOverlay() }

    /** Reads [region] and shows the meanings beside it. With [tap], only the word under the finger. */
    private fun answer(root: FrameLayout, ui: ReaderUi, source: Bitmap, region: PxBox, tap: Point?, select: SelectionView, onAgain: () -> Unit) {
        val engine = reader ?: return closeOverlay()
        val app = application as EasyReadApp
        val started = SystemClock.elapsedRealtime()
        reading = scope.launch {
            try {
                // Read a little past the box, so a letter cut by a slightly-off drag is still whole,
                // then keep only the words whose middle is inside it.
                val margin = if (tap == null) dp(14) else 0
                val wide = PxBox((region.left - margin).coerceAtLeast(0), (region.top - margin).coerceAtLeast(0),
                    (region.right + margin).coerceAtMost(source.width), (region.bottom + margin).coerceAtMost(source.height))
                val read = engine.read(source, wide)
                var words = read.words.filter { region.contains(it.box.centerX, it.box.centerY) }
                var place = region
                if (tap != null) {
                    val hit = TapMath.nearest(words, tap.x, tap.y, dp(28))
                    words = listOfNotNull(hit)
                    if (hit != null) { place = hit.box; select.mark(hit.box) }
                }
                val found = withContext(Dispatchers.IO) { WordPicker.pick(words) { app.dictionary.lookup(it) } }
                if (overlay !== root) return@launch
                val millis = SystemClock.elapsedRealtime() - started
                Log.d(TAG, "answer in $millis ms (reading ${read.millis} ms, ${read.passes} pass, ${words.size} words)")   // never the text itself
                val note = if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) "Test build: answered in ${"%.2f".format(Locale.US, millis / 1000f)} s" else null
                hintView?.visibility = View.GONE
                showCard(root, AnswerCard(ui, app, scope, found, spot(place).maxHeight, note, onAgain, ::closeOverlay), spot(place).below, ui)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {               // includes running out of memory on a very large selection
                Log.w(TAG, "reading failed", e)
                if (overlay === root) { onAgain(); hintView?.text = "I couldn't read that. Try a smaller box" }
            }
        }
    }

    private fun spot(box: PxBox) = CardSpot.beside(box.top, box.bottom, screen.y, dp(48), dp(12), dp(300))

    private fun showCard(root: FrameLayout, view: AnswerCard, below: Boolean, ui: ReaderUi) {
        card = view
        root.addView(view, FrameLayout.LayoutParams(minOf(screen.x - dp(24), dp(440)), WRAP_CONTENT,
            (if (below) Gravity.BOTTOM else Gravity.TOP) or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(48); bottomMargin = dp(48) })
        if (ui.reduced) return
        view.alpha = 0f; view.translationY = dp(if (below) 16 else -16).toFloat()
        view.animate().alpha(1f).translationY(0f).setDuration(160).start()
    }

    private fun closeOverlay() {
        val open = overlay ?: return
        overlay = null; card = null; hintView = null
        runCatching { wm.removeViewImmediate(open) }
        val picture = frame; frame = null
        val job = reading; reading = null
        // If the picture is being read right now, let that finish before freeing it.
        if (job != null && !job.isCompleted) { job.invokeOnCompletion { picture?.recycle() }; job.cancel() } else picture?.recycle()
        restoreBubble()
    }

    // ---- helpers ----

    private fun overlayParams(w: Int, h: Int, extra: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        extra or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        if (Build.VERSION.SDK_INT >= 30) {
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= 28) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    /** Full physical screen in its current rotation, including system bars and notch: the same area the capture covers. */
    @Suppress("DEPRECATION")
    private fun screenSize() = Point().also { getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealSize(it) }

    private fun reduced() = settings.reducedMotion || !ValueAnimator.areAnimatorsEnabled()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun say(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun channel(): String {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Panel Reader", NotificationManager.IMPORTANCE_LOW))
        return CHANNEL
    }

    private fun runningNotification(): Notification {
        fun action(name: String, code: Int) = PendingIntent.getService(this, code, actionIntent(this, name), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, channel())
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Panel Reader is on")
            .setContentText("Tap the bubble, then drag a box over the text.")
            .setContentIntent(action(ACTION_SHOW, 2))
            .addAction(0, "Show bubble", action(ACTION_SHOW, 2))
            .addAction(0, "Turn off", action(ACTION_STOP, 3))
            .setOngoing(true).build()
    }

    companion object {
        private const val HINT = "Drag a box over the text, or tap one word"
        private const val TAG = "PanelReader"
        private const val CHANNEL = "panel_reader"
        private const val NOTE_RUNNING = 20
        private const val NOTE_PAUSED = 21
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        const val ACTION_START = "start"
        const val ACTION_SHOW = "show"
        const val ACTION_STOP = "stop"

        private val running = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = running.asStateFlow()

        fun startIntent(context: Context, code: Int, data: Intent): Intent =
            actionIntent(context, ACTION_START).putExtra(EXTRA_CODE, code).putExtra(EXTRA_DATA, data)
        fun actionIntent(context: Context, action: String): Intent = Intent(context, PanelReaderService::class.java).setAction(action)
    }
}
