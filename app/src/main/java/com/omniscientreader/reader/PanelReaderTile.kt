package com.omniscientreader.reader

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick settings tile: starts or stops the bubble from any app, without opening Easy Read first. */
class PanelReaderTile : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = when {
                Build.VERSION.SDK_INT < ReaderSetup.MIN_SDK -> Tile.STATE_UNAVAILABLE
                PanelReaderService.isRunning.value -> Tile.STATE_ACTIVE
                else -> Tile.STATE_INACTIVE
            }
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        if (PanelReaderService.isRunning.value) {
            startService(PanelReaderService.actionIntent(this, PanelReaderService.ACTION_STOP))
            qsTile?.apply { state = Tile.STATE_INACTIVE; updateTile() }
            return
        }
        val intent = CaptureConsentActivity.intent(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            @Suppress("DEPRECATION") startActivityAndCollapse(intent)
        }
    }
}
