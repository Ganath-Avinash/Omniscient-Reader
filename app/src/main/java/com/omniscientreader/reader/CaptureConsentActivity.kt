package com.omniscientreader.reader

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.omniscientreader.MainActivity

/**
 * Invisible screen that shows Android's "start recording or casting?" question and then starts the bubble.
 * The app, the quick settings tile and the "paused" notification all start the Panel Reader through here.
 */
class CaptureConsentActivity : ComponentActivity() {
    private val ask = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == RESULT_OK && data != null) {
            ContextCompat.startForegroundService(this, PanelReaderService.startIntent(this, r.resultCode, data))
        } else {
            Toast.makeText(this, "Panel Reader needs that permission to see the panel. Nothing was started.", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return      // turned while the question is open: the answer still arrives above
        if (!ReaderSetup.canStart(Build.VERSION.SDK_INT, Settings.canDrawOverlays(this))) {
            startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "reader")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            finish()
            return
        }
        val manager = getSystemService(MediaProjectionManager::class.java)
        // Android 14+ can offer "a single app", which would go blank as soon as the reader switches apps.
        ask.launch(
            if (Build.VERSION.SDK_INT >= 34) manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
            else manager.createScreenCaptureIntent()
        )
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, CaptureConsentActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
