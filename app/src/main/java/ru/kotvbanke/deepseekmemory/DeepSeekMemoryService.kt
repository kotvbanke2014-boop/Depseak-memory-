package ru.kotvbanke.deepseekmemory

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class DeepSeekMemoryService : AccessibilityService() {
    private var lastSnapshot = ""
    private var lastCaptureAt = 0L

    private val interfaceLabels = setOf(
        "deepseek", "new chat", "search", "search chats", "history",
        "settings", "share", "copy", "edit", "delete", "regenerate",
        "stop generating", "send", "voice", "attach", "more",
        "назад", "новый чат", "поиск", "история", "настройки",
        "поделиться", "копировать", "изменить", "удалить",
        "повторить", "отправить", "голос", "ещё", "еще"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (!pkg.contains("deepseek", ignoreCase = true)) return

        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) return

        val pieces = linkedSetOf<String>()
        collect(rootInActiveWindow, pieces, 0)
        val snapshot = pieces.joinToString("\n\n").trim()
        if (snapshot.isBlank() || snapshot == lastSnapshot) return

        val now = System.currentTimeMillis()
        if (now - lastCaptureAt < 700 && snapshot.length < lastSnapshot.length) return

        lastSnapshot = snapshot
        lastCaptureAt = now
        MemoryStore.addPieces(this, pieces.toList())
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableSet<String>, depth: Int) {
        if (node == null || depth > 24 || out.size > 300) return

        // Buttons and other interactive controls often expose their labels as text.
        // Do not save those labels as if they were chat messages.
        if (!node.isClickable && !node.isFocusable && node.isVisibleToUser) {
            val value = node.text?.toString()?.trim()?.replace(Regex("\\s+"), " ")
            if (isLikelyMessage(value)) out.add(value!!)
        }

        for (i in 0 until node.childCount) {
            collect(node.getChild(i), out, depth + 1)
        }
    }

    private fun isLikelyMessage(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        if (value.length < 2 || value.length > 12000) return false
        val normalized = value.lowercase().trim()
        if (normalized in interfaceLabels) return false
        if (normalized.matches(Regex("[0-9:.,/%+\\- ]+"))) return false
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) return false
        return true
    }

    override fun onInterrupt() = Unit
}
