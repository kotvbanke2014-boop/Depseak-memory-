package ru.kotvbanke.deepseekmemory

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Captures visible text from the DeepSeek accessibility tree.
 *
 * Important: Android only exposes nodes that the app makes accessible.
 * This cannot recover messages that DeepSeek has not put into the visible
 * accessibility tree. The user must scroll older messages into view.
 */
class DeepSeekMemoryService : AccessibilityService() {

    private val interfaceLabels = setOf(
        "deepseek", "new chat", "search", "search chats", "history",
        "settings", "share", "copy", "edit", "delete", "regenerate",
        "stop generating", "send", "voice", "attach", "more",
        "назад", "новый чат", "поиск", "история", "настройки",
        "поделиться", "копировать", "изменить", "удалить",
        "повторить", "отправить", "голос", "ещё", "еще"
    )

    private data class VisibleText(
        val text: String,
        val top: Int,
        val left: Int,
        val bottom: Int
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

        // Read the screen tree once. Reading event.source first caused fragments
        // to be appended in event order rather than their on-screen order.
        val root = rootInActiveWindow ?: return
        val visible = mutableListOf<VisibleText>()
        collectVisibleText(root, visible, 0)

        // Screen coordinates provide a stable reading order: top to bottom,
        // then left to right. This is much better than accessibility traversal order.
        val ordered = visible
            .sortedWith(compareBy<VisibleText> { it.top }.thenBy { it.left })
            .map { it.text }
            .distinctBy { normalize(it) }

        if (ordered.isNotEmpty()) MemoryStore.addPieces(this, ordered)
    }

    private fun collectVisibleText(
        node: AccessibilityNodeInfo?,
        out: MutableList<VisibleText>,
        depth: Int
    ) {
        if (node == null || depth > 35 || out.size >= 1500) return

        if (node.isVisibleToUser) {
            val raw = node.text?.toString()
            val value = raw?.replace(Regex("\\s+"), " ")?.trim()
            if (isLikelyMessage(value)) {
                val rect = Rect()
                node.getBoundsInScreen(rect)
                // Ignore nodes without meaningful screen bounds.
                if (rect.width() > 0 && rect.height() > 0) {
                    out.add(VisibleText(value!!, rect.top, rect.left, rect.bottom))
                }
            }
        }

        for (i in 0 until node.childCount) {
            collectVisibleText(node.getChild(i), out, depth + 1)
        }
    }

    private fun isLikelyMessage(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        if (value.length < 2 || value.length > 12000) return false
        val normalized = normalize(value)
        if (normalized in interfaceLabels) return false
        if (normalized.matches(Regex("[0-9:.,/%+\\- ]+"))) return false
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) return false
        return true
    }

    private fun normalize(value: String): String =
        value.replace(Regex("\\s+"), " ").trim().lowercase()

    override fun onInterrupt() = Unit
}
