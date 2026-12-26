package fr.raphaub.modecoucher

import android.content.pm.PackageManager

private val diagnosticKeywords = listOf("bedtime", "sleep", "winddown", "toplevel", "main")

internal data class WellbeingDestination(val activityName: String, val simpleName: String)

@Suppress("DEPRECATION")
internal fun wellbeingDestinations(packageManager: PackageManager): List<WellbeingDestination> {
    val info = try {
        packageManager.getPackageInfo(WELLBEING_PACKAGE, PackageManager.GET_ACTIVITIES)
    } catch (_: PackageManager.NameNotFoundException) {
        return emptyList()
    }
    return info.activities.orEmpty().filter { activity ->
        val simpleName = activity.name.substringAfterLast('.')
        activity.exported && activity.enabled && activity.permission.isNullOrEmpty() &&
            diagnosticKeywords.any { keyword -> simpleName.contains(keyword, ignoreCase = true) }
    }.map { activity ->
        WellbeingDestination(activity.name, activity.name.substringAfterLast('.'))
    }.sortedBy { destination -> destination.simpleName }
}

@Suppress("DEPRECATION")
internal fun colorOsDiagnostic(packageManager: PackageManager): String {
    val resolutions = wellbeingIntentCandidates(packageManager).joinToString("\n") { (label, intent) ->
        val activity = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo
        val target = activity?.let { "${it.packageName}/${it.name}" } ?: "non résolu"
        val exported = activity?.exported ?: false
        "$label : $target (exported=$exported)"
    }
    val packageDetails = try {
        val info = packageManager.getPackageInfo(WELLBEING_PACKAGE, PackageManager.GET_ACTIVITIES)
        val allActivities = info.activities.orEmpty()
        val matchingActivities = allActivities.filter { activity ->
            val simpleName = activity.name.substringAfterLast('.')
            diagnosticKeywords.any { keyword -> simpleName.contains(keyword, ignoreCase = true) }
        }
        val activities = matchingActivities.joinToString("\n") { activity ->
            "${activity.name} (exported=${activity.exported}, enabled=${activity.enabled}, permission=${activity.permission ?: "aucune"})"
        }.ifEmpty { "Aucune activité correspondante visible" }
        "Package : ${info.packageName}\nVersion : ${info.versionName}\n" +
            "Activités correspondantes sur ${allActivities.size} :\n$activities"
    } catch (_: PackageManager.NameNotFoundException) {
        "Package $WELLBEING_PACKAGE absent ou non visible"
    }
    return "Résolution des raccourcis :\n$resolutions\n\n$packageDetails"
}
