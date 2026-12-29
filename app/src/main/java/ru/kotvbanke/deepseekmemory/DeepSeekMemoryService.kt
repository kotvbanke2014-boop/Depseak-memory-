package ru.kotvbanke.deepseekmemory

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class DeepSeekMemoryService : AccessibilityService() {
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

        val allowed = event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
        if (!allowed) return

        // Capture both the changed node and the currently visible screen.
        // MemoryStore removes exact duplicates, so repeated UI events are safe.
        val pieces = linkedSetOf<String>()
        collect(event.source, pieces, 0)
        collect(rootInActiveWindow, pieces, 0)
        if (pieces.isNotEmpty()) MemoryStore.addPieces(this, pieces.toList())
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableSet<String>, depth: Int) {
        if (node == null || depth > 30 || out.size > 1000) return
        if (node.isVisibleToUser) {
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
