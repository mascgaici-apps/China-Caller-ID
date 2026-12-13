package com.chinacallerid.caller

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Optional system Quick Settings tile for quickly showing or hiding caller-region badges. */
class CallerRegionTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val enabled = !OverlayDisplaySettings.isEnabled(this)
        OverlayDisplaySettings.setEnabled(this, enabled)
        qsTile?.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile?.label = "归属地显示"
        qsTile?.updateTile()
    }

    private fun syncTile() {
        qsTile?.state = if (OverlayDisplaySettings.isEnabled(this)) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        qsTile?.label = "归属地显示"
        qsTile?.updateTile()
    }
}
