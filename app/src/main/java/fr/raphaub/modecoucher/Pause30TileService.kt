package fr.raphaub.modecoucher

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

class Pause30TileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            label = getString(R.string.pause_tile_label)
            icon = Icon.createWithResource(this@Pause30TileService, R.drawable.ic_tile_pause)
            state = if (Pause30Store.status(this@Pause30TileService) == PauseStatus.PENDING) {
                Tile.STATE_ACTIVE
            } else {
                Tile.STATE_INACTIVE
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) {
            unlockAndRun { handleClick() }
        } else {
            handleClick()
        }
    }

    private fun handleClick() {
        if (!Pause30Store.isServiceEnabled(this)) {
            Toast.makeText(this, R.string.pause_service_required, Toast.LENGTH_LONG).show()
            launch(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val request = Pause30Store.newRequest(this)
        try {
            launch(settingsIntent(packageManager))
        } catch (_: ActivityNotFoundException) {
            Pause30Store.fail(this, request.id)
        } catch (_: SecurityException) {
            Pause30Store.fail(this, request.id)
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launch(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            startActivityAndCollapse(intent)
        }
    }
}
