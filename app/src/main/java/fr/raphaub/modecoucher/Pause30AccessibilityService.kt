package fr.raphaub.modecoucher

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class Pause30AccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var expirationRequestId: String? = null
    private var retryRequestId: String? = null
    private val expirationRunnable = object : Runnable {
        override fun run() {
            val requestId = expirationRequestId ?: return
            Pause30Store.expire(this@Pause30AccessibilityService, requestId)
            expirationRequestId = null
        }
    }
    private val retryRunnable = object : Runnable {
        override fun run() {
            val requestId = retryRequestId ?: return
            val request = Pause30Store.pendingRequest(this@Pause30AccessibilityService)
            if (request == null || request.id != requestId) {
                retryRequestId = null
                return
            }
            tryPause(request)
            val pending = Pause30Store.pendingRequest(this@Pause30AccessibilityService)
            if (pending?.id == requestId) {
                handler.postDelayed(this, RETRY_INTERVAL_MS)
            } else {
                retryRequestId = null
            }
        }
    }
    private val requestListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != Pause30Store.KEY_REQUEST_ID) return@OnSharedPreferenceChangeListener
        val request = Pause30Store.pendingRequest(this) ?: return@OnSharedPreferenceChangeListener
        scheduleExpiration(request)
        scheduleRetry(request)
        tryPause(request)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Pause30Store.recordServiceConnection(this, true)
        Pause30Store.preferences(this).registerOnSharedPreferenceChangeListener(requestListener)
        val request = Pause30Store.pendingRequest(this) ?: return
        scheduleExpiration(request)
        scheduleRetry(request)
        tryPause(request)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val request = Pause30Store.pendingRequest(this) ?: return
        Pause30Store.recordEvent(this, request.id, event?.eventType ?: -1)
        scheduleExpiration(request)
        scheduleRetry(request)
        tryPause(request)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        Pause30Store.preferences(this).unregisterOnSharedPreferenceChangeListener(requestListener)
        Pause30Store.recordServiceConnection(this, false)
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun tryPause(request: PauseRequest) {
        val root = try {
            rootInActiveWindow
        } catch (error: RuntimeException) {
            recordAttempt(request, "dernier_resultat=ERREUR_${error.javaClass.simpleName}", false)
            return
        }
        if (root == null) {
            recordAttempt(request, "dernier_resultat=RACINE_ABSENTE", false)
            return
        }
        val rootPackage = root.packageName?.toString()
        if (rootPackage != WELLBEING_PACKAGE) {
            recordAttempt(
                request,
                "dernier_resultat=MAUVAIS_PACKAGE\npackage_racine=${rootPackage ?: "null"}",
                false
            )
            return
        }
        val inspection = try {
            inspect(root)
        } catch (error: RuntimeException) {
            recordAttempt(request, "dernier_resultat=ERREUR_${error.javaClass.simpleName}", true)
            return
        }
        val clickable = inspection.clickable
        if (clickable == null) {
            recordAttempt(request, inspection.diagnostic, true)
            return
        }
        if (!Pause30Store.claim(this, request.id)) return
        var clickError: String? = null
        val clicked = try {
            clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        } catch (error: RuntimeException) {
            clickError = error.javaClass.simpleName
            false
        }
        Pause30Store.complete(
            this,
            request.id,
            if (clicked) PauseStatus.CLICKED else PauseStatus.ERROR
        )
        val clickDiagnostic = buildString {
            append(inspection.diagnostic)
            append("\nclic=").append(clicked)
            if (clickError != null) append("\nerreur_clic=").append(clickError)
        }
        recordAttempt(request, clickDiagnostic, true)
    }

    private fun recordAttempt(request: PauseRequest, diagnostic: String, fromWellbeing: Boolean) {
        Pause30Store.recordAttempt(this, request.id, diagnostic, fromWellbeing)
    }

    private fun scheduleExpiration(request: PauseRequest) {
        if (expirationRequestId == request.id) return
        expirationRequestId = request.id
        handler.removeCallbacks(expirationRunnable)
        val delay = (request.createdAt + Pause30Store.TIMEOUT_MS - System.currentTimeMillis())
            .coerceAtLeast(0L)
        handler.postDelayed(expirationRunnable, delay)
    }

    private fun scheduleRetry(request: PauseRequest) {
        if (retryRequestId == request.id) return
        retryRequestId = request.id
        handler.removeCallbacks(retryRunnable)
        handler.postDelayed(retryRunnable, RETRY_INTERVAL_MS)
    }

    private fun inspect(root: AccessibilityNodeInfo): Inspection {
        val stats = InspectionStats()
        val match = findPauseNode(root, stats, 0)
        val clickable = match?.let(::findClickableAncestor)
        val result = when {
            match == null && stats.exactLabelCount == 0 -> "LIBELLE_EXACT_INTROUVABLE"
            match == null -> "LIBELLE_EXACT_NON_VISIBLE"
            clickable == null -> "LIBELLE_TROUVE_SANS_PARENT_CLICABLE"
            else -> "BOUTON_CLICABLE_TROUVE"
        }
        val diagnostic = buildString {
            append("dernier_resultat=").append(result).append('\n')
            append("package_racine=").append(root.packageName ?: "null").append('\n')
            append("classe_racine=").append(root.className ?: "null").append('\n')
            append("noeuds_examines=").append(stats.nodes).append('\n')
            append("noeuds_visibles=").append(stats.visibleNodes).append('\n')
            append("noeuds_cliquables=").append(stats.clickableNodes).append('\n')
            append("libelles_exacts=").append(stats.exactLabelCount).append('\n')
            append("longueur_libelle_attendu=").append(PAUSE_LABEL.length).append('\n')
            append("recherche_tronquee=").append(stats.truncated).append('\n')
            append("candidats_tronques=").append(stats.candidatesTruncated).append('\n')
            stats.candidates.forEachIndexed { index, candidate ->
                append("candidat_").append(index + 1).append('=').append(candidate).append('\n')
            }
        }.toString().trimEnd()
        return Inspection(clickable, diagnostic)
    }

    @Suppress("DEPRECATION")
    private fun findPauseNode(
        root: AccessibilityNodeInfo,
        stats: InspectionStats,
        depth: Int
    ): AccessibilityNodeInfo? {
        if (stats.nodes >= MAX_NODES) {
            stats.truncated = true
            return null
        }
        stats.nodes++
        val visible = root.isVisibleToUser
        val enabled = root.isEnabled
        val clickable = root.isClickable
        val text = root.text.normalized()
        val description = root.contentDescription.normalized()
        val exactLabel = text == PAUSE_LABEL || description == PAUSE_LABEL
        val pauseKeyword = text.contains(PAUSE_KEYWORD, ignoreCase = true) ||
            description.contains(PAUSE_KEYWORD, ignoreCase = true)
        if (visible) stats.visibleNodes++
        if (clickable) stats.clickableNodes++
        if (exactLabel) stats.exactLabelCount++
        if (pauseKeyword || exactLabel || (visible && clickable)) {
            if (stats.candidates.size < MAX_CANDIDATES) {
                stats.candidates += describeNode(
                    root,
                    depth,
                    visible,
                    enabled,
                    clickable,
                    text.length,
                    description.length,
                    exactLabel,
                    pauseKeyword
                )
            } else {
                stats.candidatesTruncated = true
            }
        }
        if (visible && exactLabel) return root
        if (depth >= MAX_DEPTH) {
            stats.truncated = true
            return null
        }
        for (index in 0 until root.childCount) {
            if (stats.nodes >= MAX_NODES) {
                stats.truncated = true
                break
            }
            val child = root.getChild(index) ?: continue
            val match = findPauseNode(child, stats, depth + 1)
            if (match != null) return match
            child.recycle()
        }
        return null
    }

    private fun describeNode(
        node: AccessibilityNodeInfo,
        depth: Int,
        visible: Boolean,
        enabled: Boolean,
        clickable: Boolean,
        textLength: Int,
        descriptionLength: Int,
        exactLabel: Boolean,
        pauseKeyword: Boolean
    ): String {
        return "classe=${node.className ?: "null"}" +
            ";package=${node.packageName ?: "null"}" +
            ";visible=$visible;active=$enabled;cliquable=$clickable" +
            ";longueur_texte=$textLength;longueur_description=$descriptionLength" +
            ";libelle_exact=$exactLabel;mot_pause=$pauseKeyword;profondeur=$depth" +
            ";parent_cliquable=${clickableAncestorDepth(node)}"
    }

    private fun findClickableAncestor(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (depth < 12) {
            val candidate = current ?: return null
            val packageName = candidate.packageName?.toString()
            if (candidate.isClickable && candidate.isEnabled && candidate.isVisibleToUser &&
                (packageName == null || packageName == WELLBEING_PACKAGE)
            ) {
                return candidate
            }
            current = candidate.parent
            depth++
        }
        return null
    }

    private fun clickableAncestorDepth(node: AccessibilityNodeInfo): Int {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (depth < 12) {
            val candidate = current ?: return -1
            val packageName = candidate.packageName?.toString()
            if (candidate.isClickable && candidate.isEnabled && candidate.isVisibleToUser &&
                (packageName == null || packageName == WELLBEING_PACKAGE)
            ) {
                return depth
            }
            current = candidate.parent
            depth++
        }
        return -1
    }

    private fun CharSequence?.normalized(): String =
        this?.toString()?.replace(WHITESPACE_REGEX, " ")?.trim().orEmpty()

    private data class Inspection(val clickable: AccessibilityNodeInfo?, val diagnostic: String)

    private class InspectionStats {
        var nodes = 0
        var visibleNodes = 0
        var clickableNodes = 0
        var exactLabelCount = 0
        var truncated = false
        var candidatesTruncated = false
        val candidates = mutableListOf<String>()
    }

    private companion object {
        const val PAUSE_LABEL = "Mettre en pause 30 min"
        const val PAUSE_KEYWORD = "pause"
        const val RETRY_INTERVAL_MS = 500L
        const val MAX_NODES = 1_000
        const val MAX_DEPTH = 40
        const val MAX_CANDIDATES = 12
        val WHITESPACE_REGEX = Regex("[\\s\\u00A0\\u2007\\u202F]+")
    }
}
