package ru.kotvbanke.deepseekmemory

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var summaryEditor: EditText
    private lateinit var capturedView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 24)
        }
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(body)

        body.addView(TextView(this).apply {
            text = "DeepSeek Memory"
            textSize = 25f
            setPadding(0, 0, 0, 8)
        })
        body.addView(TextView(this).apply {
            text = "Память между чатами. Приложение сохраняет видимый текст DeepSeek на этом устройстве. Ничего не отправляется в интернет."
            textSize = 14f
            setPadding(0, 0, 0, 14)
        })

        body.addView(makeButton("Включить сбор текста") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        body.addView(makeButton("Обновить собранные сообщения") { refreshCaptured() })

        body.addView(sectionTitle("1. Собранные сообщения"))
        capturedView = TextView(this).apply {
            textSize = 13f
            setTextIsSelectable(true)
            text = "Пока ничего не собрано."
            setPadding(10, 10, 10, 10)
        }
        body.addView(capturedView, ViewGroup.LayoutParams(-1, 180))

        body.addView(makeButton("Скопировать запрос для создания памяти") {
            val raw = MemoryStore.read(this)
            if (raw.isBlank()) {
                toast("Сначала открой чаты DeepSeek и прокрути нужные сообщения.")
            } else {
                val prompt = buildMemoryPrompt(raw)
                copyText("Запрос для DeepSeek", prompt)
                toast("Запрос скопирован. Вставь его в DeepSeek.")
            }
        })

        body.addView(sectionTitle("2. Постоянная память"))
        body.addView(TextView(this).apply {
            text = "Сюда вставь краткую память, которую DeepSeek составит по запросу выше. Её можно будет добавлять в новые чаты."
            textSize = 14f
        })
        summaryEditor = EditText(this).apply {
            minLines = 5
            maxLines = 12
            gravity = android.view.Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            hint = "Например: пользователь делает игру про Ту-154М..."
            setText(MemoryStore.readSummary(this@MainActivity))
        }
        body.addView(summaryEditor, ViewGroup.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))

        body.addView(makeButton("Сохранить память") {
            MemoryStore.saveSummary(this, summaryEditor.text.toString())
            toast("Память сохранена на устройстве.")
        })
        body.addView(makeButton("Скопировать память для нового чата") {
            val summary = summaryEditor.text.toString().trim()
            if (summary.isBlank()) {
                toast("Сначала добавь и сохрани память.")
            } else {
                val contextPrompt = "Учитывай эту информацию обо мне в текущем чате. Используй её, когда она уместна, и не выдумывай факты:\n\n" + summary
                copyText("Память DeepSeek", contextPrompt)
                toast("Память скопирована. Вставь её в новый чат.")
            }
        })

        body.addView(sectionTitle("Управление данными"))
        body.addView(makeButton("Очистить собранные сообщения") {
            MemoryStore.clearCaptured(this)
            refreshCaptured()
            toast("Собранные сообщения удалены.")
        })
        body.addView(makeButton("Очистить постоянную память") {
            MemoryStore.clearSummary(this)
            summaryEditor.setText("")
            toast("Постоянная память удалена.")
        })
        body.addView(makeButton("Очистить всё") {
            MemoryStore.clear(this)
            summaryEditor.setText("")
            refreshCaptured()
            toast("Все данные приложения удалены.")
        })

        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        refreshCaptured()
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 18f
        setPadding(0, 18, 0, 8)
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { action() }
    }

    private fun refreshCaptured() {
        val raw = MemoryStore.read(this)
        capturedView.text = if (raw.isBlank()) "Пока ничего не собрано." else raw
    }

    private fun copyText(label: String, value: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    }

    private fun toast(value: String) {
        Toast.makeText(this, value, Toast.LENGTH_LONG).show()
    }

    private fun buildMemoryPrompt(raw: String): String =
        """Проанализируй собранные фрагменты переписки и создай компактную долговременную память для следующих чатов.

Правила:
1. Сохраняй устойчивые факты, интересы, текущие проекты, предпочтения и важные ограничения пользователя.
2. Не записывай случайные фразы, одноразовые вопросы и неподтверждённые догадки.
3. Не смешивай слова пользователя и ответы ассистента, если роль неясна.
4. Удали повторы. Не придумывай недостающие сведения.
5. Пиши по-русски, структурированно и кратко, но сохрани важные конкретные детали.
6. В конце выведи только готовую память, без вступления и пояснений.

Фрагменты переписки:
$raw
"""
}
