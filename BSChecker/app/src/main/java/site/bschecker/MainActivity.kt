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
    // Only names strongly associated with cheat tools or unofficial Brawl Stars clients.
    private val markers = listOf(
        "gameguardian", "lucky patcher", "nulls brawl", "null's brawl",
        "brawl stars private server", "bsmod", "sb mod", "mod menu",
        "brawlcheats", "brawl cheats"
    )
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
        val sub = TextView(this).apply { text = "Проверка на читы • v0.02"; textSize = 14f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER }
        status = TextView(this).apply { text = "Готов к проверке"; textSize = 15f; setTextColor(Color.rgb(110, 210, 170)); setPadding(0, 24, 0, 16) }
        val apps = Button(this).apply {
            text = "Проверить приложения"
            setOnClickListener { scanApps() }
        }
        val folders = Button(this).apply {
            text = "Разрешить доступ к хранилищу"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(intent, picker)
            }
        }
        output = TextView(this).apply { text = "Результаты проверки появятся здесь."; textSize = 13f; setTextColor(Color.WHITE); setPadding(0, 18, 0, 0) }
        val scroll = ScrollView(this).apply { addView(output) }
        bg.addView(title); bg.addView(sub); bg.addView(status); bg.addView(apps); bg.addView(folders)
        bg.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(bg)
    }

    private fun matches(value: String): List<String> {
        val text = value.lowercase(Locale.ROOT)
        return markers.filter { text.contains(it) }
    }

    private fun scanApps() {
        findings.clear()
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (app in apps) {
            val label = pm.getApplicationLabel(app).toString()
            val hits = matches(label + " " + app.packageName)
            if (hits.isNotEmpty()) findings.add("Приложение: $label\nПакет: ${app.packageName}")
        }
        status.text = "Проверка приложений завершена"
        showResults()
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != picker || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            status.text = "Не удалось получить доступ"
            return
        }
        val root = DocumentFile.fromTreeUri(this, uri) ?: return
        findings.clear()
        scanTree(root, 0)
        status.text = "Проверка выбранной папки завершена"
        showResults()
    }

    private fun scanTree(dir: DocumentFile, depth: Int) {
        if (depth > 12) return
        val children = try { dir.listFiles() } catch (_: Exception) { emptyArray<DocumentFile>() }
        for (f in children) {
            val name = f.name ?: continue
            if (matches(name).isNotEmpty()) {
                findings.add("Файл или папка: $name")
            }
            if (f.isDirectory) scanTree(f, depth + 1)
        }
    }

    private fun showResults() {
        output.text = if (findings.isEmpty()) {
            "Подозрительных совпадений не найдено."
        } else {
            findings.distinct().joinToString("\n\n")
        }
    }
}
