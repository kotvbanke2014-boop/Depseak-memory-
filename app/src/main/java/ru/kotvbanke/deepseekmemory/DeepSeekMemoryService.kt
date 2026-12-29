package ru.kotvbanke.deepseekmemory

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class DeepSeekMemoryService : AccessibilityService() {
    private var lastSnapshot = ""
    private var lastCaptureAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (!pkg.contains("deepseek", ignoreCase = true)) return

        // Ignore noisy selection/focus events. Capture after content or window changes.
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) return

        val pieces = linkedSetOf<String>()
        collect(rootInActiveWindow, pieces, 0)
        val snapshot = pieces.joinToString("\n\n").trim()
        if (snapshot.isBlank() || snapshot == lastSnapshot) return

        val now = System.currentTimeMillis()
        // Avoid processing a burst of identical UI updates.
        if (now - lastCaptureAt < 700 && snapshot.length < lastSnapshot.length) return

        lastSnapshot = snapshot
        lastCaptureAt = now
        MemoryStore.addPieces(this, pieces.toList())
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableSet<String>, depth: Int) {
        if (node == null || depth > 24 || out.size > 500) return
        val value = node.text?.toString()?.trim()
        if (!value.isNullOrBlank() && value.length > 1) out.add(value)

        val description = node.contentDescription?.toString()?.trim()
        if (!description.isNullOrBlank() && description.length > 1) out.add(description)

        for (i in 0 until node.childCount) {
            collect(node.getChild(i), out, depth + 1)
        }
    }

    override fun onInterrupt() = Unit
}
