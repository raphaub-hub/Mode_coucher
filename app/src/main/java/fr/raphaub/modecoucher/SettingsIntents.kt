package fr.raphaub.modecoucher

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

private const val ACTION_DIGITAL_WELLBEING = "android.settings.DIGITAL_WELLBEING_SETTINGS"
internal const val WELLBEING_PACKAGE = "com.google.android.apps.wellbeing"
private const val WIND_DOWN_ENTRY_ACTIVITY =
    "com.google.android.apps.wellbeing.winddown.ui.WindDownEntryActivity"
private const val WIND_DOWN_AUTOMATIC_ZEN_RULE_ENTRY_ACTIVITY =
    "com.google.android.apps.wellbeing.winddown.ui.WindDownAutomaticZenRuleEntryActivity"
private const val WELLBEING_TOP_LEVEL_ACTIVITY =
    "com.google.android.apps.wellbeing.settings.TopLevelSettingsActivity"

internal fun wellbeingIntentCandidates(packageManager: PackageManager): List<Pair<String, Intent>> {
    val candidates = mutableListOf(
        "Mode coucher confirmé" to Intent().setComponent(
            ComponentName(WELLBEING_PACKAGE, WIND_DOWN_ENTRY_ACTIVITY)
        ),
        "Mode coucher confirmé, repli" to Intent().setComponent(
            ComponentName(WELLBEING_PACKAGE, WIND_DOWN_AUTOMATIC_ZEN_RULE_ENTRY_ACTIVITY)
        ),
        "Activité Bien-être explicite" to Intent().setComponent(
            ComponentName(WELLBEING_PACKAGE, WELLBEING_TOP_LEVEL_ACTIVITY)
        ),
        "Intent public Android" to Intent(ACTION_DIGITAL_WELLBEING)
    )
    packageManager.getLaunchIntentForPackage(WELLBEING_PACKAGE)?.let { intent ->
        candidates += "Icône Bien-être numérique" to intent
    }
    return candidates
}

internal fun settingsIntent(packageManager: PackageManager): Intent {
    val selected = wellbeingIntentCandidates(packageManager).firstOrNull { (_, intent) ->
        val activity = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo
        activity != null && activity.exported && activity.permission.isNullOrEmpty()
    }?.second
    return (selected ?: Intent(Settings.ACTION_SETTINGS)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
