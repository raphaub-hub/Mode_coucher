package fr.raphaub.modecoucher

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

private const val ACTION_DIGITAL_WELLBEING = "android.settings.DIGITAL_WELLBEING_SETTINGS"

internal fun settingsIntent(packageManager: PackageManager): Intent {
    val digitalWellbeing = Intent(ACTION_DIGITAL_WELLBEING)
    val action = if (digitalWellbeing.resolveActivity(packageManager) != null) {
        ACTION_DIGITAL_WELLBEING
    } else {
        Settings.ACTION_SETTINGS
    }
    return Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
