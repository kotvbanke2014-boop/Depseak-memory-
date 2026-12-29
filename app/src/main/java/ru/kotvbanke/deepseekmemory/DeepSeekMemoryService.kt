package ru.kotvbanke.deepseekmemory

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class DeepSeekMemoryService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        // Capture is limited to the DeepSeek app package. Package id will be verified on device.
        if (!pkg.contains("deepseek", ignoreCase = true)) return
        val pieces = mutableListOf<String>()
        event.text?.forEach { pieces.add(it.toString()) }
        collect(rootInActiveWindow, pieces, 0)
        val text = pieces.distinct().joinToString("\n").take(12_000)
        if (text.isNotBlank()) MemoryStore.add(this, text)
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
        if (node == null || depth > 18 || out.size > 300) return
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let(out::add)
        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let(out::add)
        for (i in 0 until node.childCount) collect(node.getChild(i), out, depth + 1)
    }

    override fun onInterrupt() = Unit
}
