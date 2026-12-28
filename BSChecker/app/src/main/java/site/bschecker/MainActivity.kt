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
    // Narrow, Brawl Stars/cheat-related indicators only. A match is a clue, not proof.
    private val markers = listOf(
        "gameguardian", "game guardian", "lucky patcher",
        "brawlcheats", "brawl cheats", "brawl hack", "brawl_hack",
        "brawl stars hack", "brawlstarshack", "bs hack", "bshack",
        "bsmod", "brawlmod", "brawl mod menu", "mod menu brawl",
        "xmodgames", "sb game hacker", "cheat engine"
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
        val sub = TextView(this).apply { text = "Только читы и их остатки • v0.03"; textSize = 14f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER }
        status = TextView(this).apply { text = "Готов к проверке"; textSize = 15f; setTextColor(Color.rgb(110, 210, 170)); setPadding(0, 24, 0, 16) }
        val apps = Button(this).apply {
            text = "Проверить установленные приложения"
            setOnClickListener { scanApps() }
        }
        val folders = Button(this).apply {
            text = "Проверить файлы и скрытые папки"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(intent, picker)
            }
        }
        output = TextView(this).apply { text = "Показываются только совпадения по названиям читов."; textSize = 13f; setTextColor(Color.WHITE); setPadding(0, 18, 0, 0) }
        val scroll = ScrollView(this).apply { addView(output) }
        bg.addView(title); bg.addView(sub); bg.addView(status); bg.addView(apps); bg.addView(folders)
        bg.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(bg)
    }

    private fun matches(value: String): List<String> {
        val normalized = value.lowercase(Locale.ROOT).replace('-', ' ').replace('_', ' ')
        return markers.filter { normalized.contains(it) }
    }

    private fun scanApps() {
        findings.clear()
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (app in apps) {
            val label = pm.getApplicationLabel(app).toString()
            if (matches(label + " " + app.packageName).isNotEmpty()) {
                findings.add("Подозрительное приложение: $label")
            }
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
        status.text = "Проверка файлов, включая доступные скрытые папки, завершена"
        showResults()
    }

    private fun scanTree(dir: DocumentFile, depth: Int) {
        if (depth > 20) return
        // Do not skip dot-prefixed/hidden directories. SAF only exposes locations
        // the user selected and Android's document provider allows this app to read.
        val children = try { dir.listFiles() } catch (_: Exception) { emptyArray<DocumentFile>() }
        for (f in children) {
            val name = f.name ?: continue
            if (matches(name).isNotEmpty()) {
                val kind = if (f.isDirectory) "Папка" else "Файл/остаток APK"
                findings.add("$kind с названием, связанным с читами: $name")
            }
            if (f.isDirectory) scanTree(f, depth + 1)
        }
    }

    private fun showResults() {
        output.text = if (findings.isEmpty()) {
            "Совпадений по названиям читов не найдено."
        } else {
            findings.distinct().joinToString("\n\n")
        }
    }
}
