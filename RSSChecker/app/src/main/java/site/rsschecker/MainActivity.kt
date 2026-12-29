package site.rsschecker

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
    private lateinit var query: EditText
    private lateinit var status: TextView
    private lateinit var results: LinearLayout
    private val matches = mutableListOf<String>()
    private val picker = 72
    private val bg = Color.rgb(9, 14, 25)
    private val card = Color.rgb(20, 29, 46)
    private val accent = Color.rgb(91, 145, 255)
    private val markers = listOf(
        "delta", "realistic street soccer", "realisticstreetsoccer",
        "rss script", "rssscript", "rss exploit", "rss executor",
        "street soccer script", "street soccer exploit"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
            setBackgroundColor(bg)
        }
        page.addView(label("RSS CHECKER", 25f, Color.WHITE, true))
        page.addView(label("Realistic Street Soccer • Roblox", 13f, Color.LTGRAY))
        val intro = label("Поиск папок по названию, которое ты введёшь, или проверка доступных имён на маркеры Delta и RSS.", 14f, Color.rgb(210,220,238))
        intro.setPadding(0, dp(22), 0, dp(18))
        page.addView(intro)
        query = EditText(this).apply {
            hint = "Введи название папки для поиска"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 14f
            isSingleLine = true
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = shape(card, 14)
        }
        page.addView(query, LinearLayout.LayoutParams(-1, -2))
        val scan = TextView(this).apply {
            text = "Выбрать папку и начать поиск"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = shape(accent, 15)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(intent, picker)
            }
        }
        val scanParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
        page.addView(scan, scanParams)
        status = label("Ожидание проверки", 14f, Color.WHITE, true)
        status.setPadding(0, dp(22), 0, dp(10))
        page.addView(status)
        val scroll = ScrollView(this)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(results)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        addResult("Выбери папку для проверки.", "Сканируются только данные, к которым Android предоставит доступ.", false)
        val note = label("Важно: совпадение по имени не доказывает использование читов. Этот чекер не выдаёт бан автоматически. Решение принимает модератор после проверки. Полностью удалённые файлы и недоступные Android папки обнаружить нельзя.", 11f, Color.LTGRAY)
        note.setPadding(0, dp(16), 0, 0)
        page.addView(note)
        setContentView(page)
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != picker || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            status.text = "Нет доступа к выбранной папке"
            return
        }
        val root = DocumentFile.fromTreeUri(this, uri) ?: return
        matches.clear()
        val needle = query.text.toString().trim()
        scan(root, 0, needle)
        results.removeAllViews()
        status.text = "Проверка завершена • совпадений: ${matches.distinct().size}"
        if (matches.isEmpty()) {
            addResult("Папки с таким названием не найдены", "В выбранной доступной папке папок с таким названием нет.", false)
        } else {
            matches.distinct().forEach { addResult(it, "Совпадение по названию. Проверь содержимое вручную.", true) }
        }
    }

    private fun scan(dir: DocumentFile, depth: Int, needle: String) {
        if (depth > 20) return
        val children = try { dir.listFiles() } catch (_: Exception) { emptyArray<DocumentFile>() }
        for (entry in children) {
            val name = entry.name ?: continue
            val lowered = name.lowercase()
            val found = if (needle.isNotBlank()) entry.isDirectory && lowered.contains(needle.lowercase()) else markers.any { lowered.contains(it) }
            if (found) {
                val type = if (entry.isDirectory) "Папка" else "Файл"
                matches.add("$type: $name")
            }
            if (entry.isDirectory) scan(entry, depth + 1, needle)
        }
    }

    private fun addResult(title: String, detail: String, warning: Boolean) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = shape(card, 14)
        }
        item.addView(label((if (warning) "•  " else "✓  ") + title, 14f, if (warning) Color.rgb(255,190,110) else Color.WHITE, true))
        val sub = label(detail, 11f, Color.LTGRAY)
        sub.setPadding(0, dp(5), 0, 0)
        item.addView(sub)
        results.addView(item, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
    }
}
