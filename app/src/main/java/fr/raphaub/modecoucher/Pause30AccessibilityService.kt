package fr.raphaub.modecoucher

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class Pause30AccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var expirationRequestId: String? = null
    private val expirationRunnable = object : Runnable {
        override fun run() {
            val requestId = expirationRequestId ?: return
            Pause30Store.expire(this@Pause30AccessibilityService, requestId)
            expirationRequestId = null
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val request = Pause30Store.pendingRequest(this) ?: return
        scheduleExpiration(request)
        tryPause(request)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val request = Pause30Store.pendingRequest(this) ?: return
        scheduleExpiration(request)
        tryPause(request)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun tryPause(request: PauseRequest) {
        val clickable = try {
            val root = rootInActiveWindow
            if (root == null || root.packageName?.toString() != WELLBEING_PACKAGE) {
                null
            } else {
                findPauseNode(root)?.let(::findClickableAncestor)
            }
        } catch (_: RuntimeException) {
            null
        } ?: return
        if (!Pause30Store.claim(this, request.id)) return
        val clicked = try {
            clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        } catch (_: RuntimeException) {
            false
        }
        Pause30Store.complete(
            this,
            request.id,
            if (clicked) PauseStatus.CLICKED else PauseStatus.ERROR
        )
    }

    private fun scheduleExpiration(request: PauseRequest) {
        if (expirationRequestId == request.id) return
        expirationRequestId = request.id
        handler.removeCallbacksAndMessages(null)
        val delay = (request.createdAt + Pause30Store.TIMEOUT_MS - System.currentTimeMillis())
            .coerceAtLeast(0L)
        handler.postDelayed(expirationRunnable, delay)
    }

    private fun findPauseNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val candidates = root.findAccessibilityNodeInfosByText(PAUSE_LABEL) ?: return null
        return candidates.firstOrNull { node ->
            node.isVisibleToUser && node.isEnabled &&
                node.packageName?.toString() == WELLBEING_PACKAGE &&
                (node.text.normalized() == PAUSE_LABEL ||
                    node.contentDescription.normalized() == PAUSE_LABEL)
        }
    }

    private fun findClickableAncestor(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (depth < 6) {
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

    private fun CharSequence?.normalized(): String =
        this?.toString()?.replace('\u00A0', ' ')?.trim().orEmpty()

    private companion object {
        const val PAUSE_LABEL = "Mettre en pause 30 min"
    }
}
