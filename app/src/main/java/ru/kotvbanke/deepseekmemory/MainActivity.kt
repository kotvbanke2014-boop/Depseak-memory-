package ru.kotvbanke.deepseekmemory

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.method.ScrollingMovementMethod
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var content: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val activity = this
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
        }
        val title = TextView(activity).apply {
            text = "DeepSeek Memory"
            textSize = 24f
        }
        content = TextView(activity).apply {
            textSize = 14f
            movementMethod = ScrollingMovementMethod()
            text = "Пока нет сохранённого текста."
        }
        val settings = Button(activity).apply {
            text = "Включить службу доступности"
            setOnClickListener {
                activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val refresh = Button(activity).apply {
            text = "Обновить"
            setOnClickListener { showSaved() }
        }
        val copy = Button(activity).apply {
            text = "Копировать текст"
            setOnClickListener {
                val clip = activity.getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clip.setPrimaryClip(android.content.ClipData.newPlainText("DeepSeek memory", MemoryStore.read(activity)))
                Toast.makeText(activity, "Скопировано", Toast.LENGTH_SHORT).show()
            }
        }
        val clear = Button(activity).apply {
            text = "Очистить сохранённое"
            setOnClickListener {
                MemoryStore.clear(activity)
                showSaved()
            }
        }
        root.addView(title)
        root.addView(settings)
        root.addView(refresh)
        root.addView(copy)
        root.addView(clear)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        showSaved()
    }

    private fun showSaved() {
        val saved = MemoryStore.read(this)
        content.text = if (saved.isBlank()) "Пока нет сохранённого текста." else saved
    }
}
