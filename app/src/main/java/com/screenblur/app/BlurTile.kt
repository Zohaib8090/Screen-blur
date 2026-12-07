package com.screenblur.app

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile: one swipe to switch privacy blur on/off. */
class BlurTile : TileService() {
    override fun onStartListening() { sync() }
    override fun onClick() {
        val p = Prefs(this); p.enabled = !p.enabled
        PrivacyService.instance?.schedule(); sync()
    }
    private fun sync() { qsTile?.apply {
        state = if (Prefs(this@BlurTile).enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        updateTile()
    } }
}
