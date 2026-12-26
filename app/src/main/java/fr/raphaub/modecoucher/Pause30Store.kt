package fr.raphaub.modecoucher

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import java.util.UUID

internal enum class PauseStatus {
    IDLE,
    PENDING,
    CLICKING,
    CLICKED,
    ERROR,
    EXPIRED
}

internal data class PauseRequest(val id: String, val createdAt: Long)

internal object Pause30Store {
    const val TIMEOUT_MS = 30_000L
    internal const val KEY_REQUEST_ID = "request_id"
    private const val PREFS_NAME = "pause30"
    private const val KEY_CREATED_AT = "created_at"
    private const val KEY_STATUS = "status"
    private const val KEY_DIAGNOSTIC = "diagnostic"
    private const val KEY_WELLBEING_DIAGNOSTIC = "wellbeing_diagnostic"
    private const val KEY_ATTEMPTS = "attempts"
    private const val KEY_EVENTS = "events"
    private const val KEY_LAST_EVENT_TYPE = "last_event_type"
    private const val KEY_SERVICE_CONNECTED = "service_connected"
    private const val KEY_SERVICE_HEARTBEAT = "service_heartbeat"

    @Synchronized
    fun newRequest(context: Context): PauseRequest {
        val request = PauseRequest(UUID.randomUUID().toString(), System.currentTimeMillis())
        preferences(context).edit()
            .putString(KEY_REQUEST_ID, request.id)
            .putLong(KEY_CREATED_AT, request.createdAt)
            .putString(KEY_STATUS, PauseStatus.PENDING.name)
            .putString(KEY_DIAGNOSTIC, "")
            .putString(KEY_WELLBEING_DIAGNOSTIC, "")
            .putInt(KEY_ATTEMPTS, 0)
            .putInt(KEY_EVENTS, 0)
            .putInt(KEY_LAST_EVENT_TYPE, -1)
            .apply()
        return request
    }

    @Synchronized
    fun pendingRequest(context: Context): PauseRequest? {
        val prefs = preferences(context)
        val request = readRequest(prefs) ?: return null
        val status = readStatus(prefs)
        if (status != PauseStatus.PENDING && status != PauseStatus.CLICKING) return null
        if (isExpired(request.createdAt)) {
            writeStatus(prefs, request.id, PauseStatus.EXPIRED)
            return null
        }
        return if (status == PauseStatus.PENDING) request else null
    }

    @Synchronized
    fun claim(context: Context, requestId: String): Boolean {
        val prefs = preferences(context)
        val request = readRequest(prefs) ?: return false
        if (request.id != requestId || readStatus(prefs) != PauseStatus.PENDING) return false
        if (isExpired(request.createdAt)) {
            writeStatus(prefs, request.id, PauseStatus.EXPIRED)
            return false
        }
        prefs.edit().putString(KEY_STATUS, PauseStatus.CLICKING.name).apply()
        return true
    }

    fun complete(context: Context, requestId: String, status: PauseStatus) {
        updateStatus(context, requestId, setOf(PauseStatus.CLICKING), status)
    }

    fun fail(context: Context, requestId: String) {
        updateStatus(
            context,
            requestId,
            setOf(PauseStatus.PENDING, PauseStatus.CLICKING),
            PauseStatus.ERROR
        )
    }

    fun expire(context: Context, requestId: String) {
        updateStatus(
            context,
            requestId,
            setOf(PauseStatus.PENDING, PauseStatus.CLICKING),
            PauseStatus.EXPIRED
        )
    }

    @Synchronized
    fun status(context: Context): PauseStatus {
        val prefs = preferences(context)
        val request = readRequest(prefs) ?: return PauseStatus.IDLE
        val current = readStatus(prefs)
        if ((current == PauseStatus.PENDING || current == PauseStatus.CLICKING) &&
            isExpired(request.createdAt)
        ) {
            writeStatus(prefs, request.id, PauseStatus.EXPIRED)
            return PauseStatus.EXPIRED
        }
        return current
    }

    fun isServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, Pause30AccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabledServices.split(':').any { flattened ->
            ComponentName.unflattenFromString(flattened) == expected
        }
    }

    fun recordServiceConnection(context: Context, connected: Boolean) {
        preferences(context).edit()
            .putBoolean(KEY_SERVICE_CONNECTED, connected)
            .putLong(KEY_SERVICE_HEARTBEAT, System.currentTimeMillis())
            .apply()
    }

    @Synchronized
    fun recordEvent(context: Context, requestId: String, eventType: Int) {
        val prefs = preferences(context)
        if (prefs.getString(KEY_REQUEST_ID, null) != requestId) return
        prefs.edit()
            .putInt(KEY_EVENTS, prefs.getInt(KEY_EVENTS, 0) + 1)
            .putInt(KEY_LAST_EVENT_TYPE, eventType)
            .putLong(KEY_SERVICE_HEARTBEAT, System.currentTimeMillis())
            .apply()
    }

    @Synchronized
    fun recordAttempt(context: Context, requestId: String, diagnostic: String, fromWellbeing: Boolean) {
        val prefs = preferences(context)
        if (prefs.getString(KEY_REQUEST_ID, null) != requestId) return
        val editor = prefs.edit()
            .putInt(KEY_ATTEMPTS, prefs.getInt(KEY_ATTEMPTS, 0) + 1)
            .putString(KEY_DIAGNOSTIC, diagnostic)
            .putLong(KEY_SERVICE_HEARTBEAT, System.currentTimeMillis())
        if (fromWellbeing) {
            editor.putString(KEY_WELLBEING_DIAGNOSTIC, diagnostic)
        }
        editor.apply()
    }

    @Synchronized
    fun diagnostic(context: Context): String {
        val prefs = preferences(context)
        val heartbeat = prefs.getLong(KEY_SERVICE_HEARTBEAT, 0L)
        val heartbeatAge = if (heartbeat > 0L) {
            (System.currentTimeMillis() - heartbeat).coerceAtLeast(0L) / 1_000L
        } else {
            -1L
        }
        val lastDiagnostic = prefs.getString(KEY_DIAGNOSTIC, "").orEmpty()
        val wellbeingDiagnostic = prefs.getString(KEY_WELLBEING_DIAGNOSTIC, "").orEmpty()
        val selectedDiagnostic = wellbeingDiagnostic.ifEmpty { lastDiagnostic }
        val source = if (wellbeingDiagnostic.isNotEmpty()) "WELLBEING" else "DERNIERE_TENTATIVE"
        return buildString {
            append("Diagnostic pause :\n")
            append("statut=").append(readStatus(prefs)).append('\n')
            append("service_connecte_declare=").append(prefs.getBoolean(KEY_SERVICE_CONNECTED, false)).append('\n')
            append("signal_recent=").append(heartbeat > 0L && heartbeatAge <= 15L).append('\n')
            append("dernier_signal_secondes=").append(heartbeatAge).append('\n')
            append("evenements=").append(prefs.getInt(KEY_EVENTS, 0)).append('\n')
            append("type_dernier_evenement=").append(prefs.getInt(KEY_LAST_EVENT_TYPE, -1)).append('\n')
            append("tentatives=").append(prefs.getInt(KEY_ATTEMPTS, 0)).append('\n')
            append("source_diagnostic=").append(source).append('\n')
            if (selectedDiagnostic.isEmpty()) {
                append("dernier_resultat=AUCUN_ESSAI")
            } else {
                append(selectedDiagnostic)
            }
        }
    }

    private fun updateStatus(
        context: Context,
        requestId: String,
        allowedStates: Set<PauseStatus>,
        newStatus: PauseStatus
    ) {
        synchronized(this) {
            val prefs = preferences(context)
            if (prefs.getString(KEY_REQUEST_ID, null) != requestId) return
            if (readStatus(prefs) !in allowedStates) return
            prefs.edit().putString(KEY_STATUS, newStatus.name).apply()
        }
    }

    private fun writeStatus(prefs: SharedPreferences, requestId: String, status: PauseStatus) {
        if (prefs.getString(KEY_REQUEST_ID, null) != requestId) return
        prefs.edit().putString(KEY_STATUS, status.name).apply()
    }

    private fun readRequest(prefs: SharedPreferences): PauseRequest? {
        val id = prefs.getString(KEY_REQUEST_ID, null) ?: return null
        val createdAt = prefs.getLong(KEY_CREATED_AT, 0L)
        if (createdAt <= 0L) return null
        return PauseRequest(id, createdAt)
    }

    private fun readStatus(prefs: SharedPreferences): PauseStatus {
        val raw = prefs.getString(KEY_STATUS, null) ?: return PauseStatus.IDLE
        return PauseStatus.values().firstOrNull { status -> status.name == raw } ?: PauseStatus.IDLE
    }

    private fun isExpired(createdAt: Long): Boolean {
        val age = System.currentTimeMillis() - createdAt
        return age < 0L || age >= TIMEOUT_MS
    }

    internal fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
