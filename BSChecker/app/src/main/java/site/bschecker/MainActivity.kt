package site.bschecker

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import androidx.documentfile.provider.DocumentFile
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var status: TextView
    private val findings = mutableListOf<String>()
    private val markers = listOf("brawl", "nulls", "private server", "mod menu", "cheat", "hack", "inject", "lucky patcher", "gameguardian", "virtual", "bypass", "sb mod", "bsmod")
    private val picker = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 25)
        window.navigationBarColor = Color.rgb(12, 16, 25)
        val bg = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 30, 22, 20)
            setBackgroundColor(Color.rgb(12, 16, 25))
        }
        val title = TextView(this).apply { text = "BS CHECKER"; textSize = 27f; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        val sub = TextView(this).apply { text = "Локальная проверка устройства"; textSize = 14f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER }
        status = TextView(this).apply { text = "Готов к сканированию"; textSize = 15f; setTextColor(Color.rgb(110, 210, 170)); setPadding(0, 24, 0, 16) }
        val apps = Button(this).apply { text = "Проверить установленные приложения"; setOnClickListener { scanApps() } }
        val folders = Button(this).apply { text = "Выбрать папку для поиска остатков"; setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), picker) } }
        val all = Button(this).apply { text = "Полная проверка"; setOnClickListener { scanApps(); startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), picker) } }
        output = TextView(this).apply { text = "Результаты появятся здесь."; textSize = 13f; setTextColor(Color.WHITE); setPadding(0, 18, 0, 0) }
        val scroll = ScrollView(this).apply { addView(output) }
        bg.addView(title); bg.addView(sub); bg.addView(status); bg.addView(apps); bg.addView(folders); bg.addView(all)
        bg.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(bg)
    }

    private fun scanApps() {
        findings.clear()
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (app in apps) {
            val label = pm.getApplicationLabel(app).toString()
            val hay = (label + " " + app.packageName).lowercase(Locale.ROOT)
            val hits = markers.filter { hay.contains(it) }
            if (hits.isNotEmpty()) findings.add("ПРОВЕРИТЬ приложение: $label\n${app.packageName}\nСовпадения: ${hits.joinToString()}")
        }
        status.text = "Проверка приложений завершена: ${apps.size} доступно"
        showResults("Установленные приложения")
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != picker || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val root = DocumentFile.fromTreeUri(this, uri) ?: return
        val before = findings.size
        scanTree(root, 0)
        status.text = "Сканирование выбранной папки завершено"
        showResults("Файлы и папки (новых совпадений: ${findings.size - before})")
    }

    private fun scanTree(dir: DocumentFile, depth: Int) {
        if (depth > 12) return
        val children = try { dir.listFiles() } catch (_: Exception) { emptyArray<DocumentFile>() }
        for (f in children) {
            val name = f.name ?: continue
            val lower = name.lowercase(Locale.ROOT)
            val hits = markers.filter { lower.contains(it) }
            if (hits.isNotEmpty()) findings.add("ПРОВЕРИТЬ путь: ${f.uri}\nИмя: $name\nСовпадения: ${hits.joinToString()}")
            if (f.isFile && (lower.endsWith(".apk") || lower.endsWith(".xapk") || lower.endsWith(".apks"))) findings.add("APK-АРХИВ: $name\nПуть: ${f.uri}\nСодержимое не анализировалось.")
            if (f.isDirectory) scanTree(f, depth + 1)
        }
    }

    private fun showResults(header: String) {
        val body = if (findings.isEmpty()) "Совпадений по простым признакам не найдено.\nЭто не доказывает отсутствие читов." else findings.distinct().joinToString("\n\n")
        output.text = "$header\n\n$body\n\nВажно: совпадение по названию — только повод проверить файл вручную. Это не доказательство чита."
    }
}
