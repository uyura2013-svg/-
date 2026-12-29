package site.bschecker

import android.app.Activity
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.*
import androidx.documentfile.provider.DocumentFile
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var results: LinearLayout
    private lateinit var status: TextView
    private lateinit var count: TextView
    private val findings = mutableListOf<String>()
    private var filenameQuery = ""
    private val markers = listOf(
        "gameguardian", "game guardian", "lucky patcher",
        "brawlcheats", "brawl cheats", "brawl hack", "brawl_hack",
        "brawl stars hack", "brawlstarshack", "bs hack", "bshack",
        "bsmod", "brawlmod", "brawl mod menu", "mod menu brawl",
        "xmodgames", "sb game hacker", "cheat engine"
    )
    private val picker = 41
    private val bgColor = Color.rgb(10, 14, 23)
    private val cardColor = Color.rgb(20, 27, 40)
    private val accent = Color.rgb(105, 145, 255)
    private val muted = Color.rgb(151, 164, 185)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(18))
            setBackgroundColor(bgColor)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = TextView(this).apply {
            text = "✓"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            background = shape(accent, 18)
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        heading.addView(label("BS CHECKER", 23f, Color.WHITE, true))
        heading.addView(label("Проверка устройства • v0.03", 13f, muted))
        header.addView(mark)
        header.addView(heading)
        content.addView(header)

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = shape(cardColor, 18)
        }
        statusCard.addView(label("СОСТОЯНИЕ ПРОВЕРКИ", 10f, muted, true))
        status = label("Готово к проверке", 16f, Color.WHITE, true)
        status.setPadding(0, dp(7), 0, 0)
        statusCard.addView(status)
        count = label("Совпадений пока нет", 12f, muted)
        count.setPadding(0, dp(4), 0, 0)
        statusCard.addView(count)
        val statusParams = LinearLayout.LayoutParams(-1, -2)
        statusParams.topMargin = dp(24)
        content.addView(statusCard, statusParams)

        val appButton = actionButton("▣", "Проверить приложения", "Поиск известных названий читов") { scanApps() }
        val fileButton = actionButton("⌕", "Проверить файлы и папки", "Включая доступные скрытые папки") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(intent, picker)
        }
        val buttonParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
        content.addView(appButton, buttonParams)
        content.addView(fileButton, buttonParams)

        val filenameInput = EditText(this).apply {
            hint = "Название файла или папки"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            textSize = 14f
            isSingleLine = true
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = shape(cardColor, 14)
        }
        val searchButton = actionButton("⌕", "Найти по названию", "Поиск точного слова в выбранной папке") {
            filenameQuery = filenameInput.text.toString().trim()
            if (filenameQuery.isBlank()) {
                status.text = "Сначала введи название"
            } else {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(intent, picker)
            }
        }
        content.addView(filenameInput, buttonParams)
        content.addView(searchButton, buttonParams)

        val resultTitle = label("РЕЗУЛЬТАТЫ", 11f, muted, true)
        resultTitle.setPadding(dp(2), dp(25), 0, dp(10))
        content.addView(resultTitle)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(results)
        addResult("Пока нет результатов", "Запусти одну из проверок выше.", false)

        val note = label("Совпадение по названию — только повод проверить объект вручную, не доказательство читов. Android не даёт доступ ко всем данным и полностью удалённым файлам.", 11f, muted)
        note.setPadding(dp(2), dp(18), dp(2), dp(10))
        content.addView(note)

        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        val root = FrameLayout(this)
        root.addView(page, FrameLayout.LayoutParams(-1, -1))

        val intro = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.argb(238, 7, 13, 27), Color.argb(225, 22, 32, 54))
            )
        }
        val glass = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(28), dp(22), dp(24))
            background = GradientDrawable().apply {
                setColor(Color.argb(105, 190, 210, 255))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.argb(115, 220, 235, 255))
            }
            elevation = dp(12).toFloat()
        }
        val hello = label("BS CHECKER", 13f, Color.rgb(170, 195, 255), true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.18f
        }
        val greeting = label("Здравствуйте! 👋", 25f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(12))
        }
        val welcomeText = label(
            "Вы попали на проверку читов чекером.\nУдачи на проверке! 🤗",
            16f, Color.rgb(230, 237, 250)
        ).apply {
            gravity = Gravity.CENTER
            setLineSpacing(dp(5).toFloat(), 1f)
        }
        val start = TextView(this).apply {
            text = "Начать проверку  →"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(83, 123, 245), Color.rgb(112, 91, 225))
            ).apply { cornerRadius = dp(16).toFloat() }
            setPadding(dp(22), dp(15), dp(22), dp(15))
            isClickable = true
            isFocusable = true
        }
        val startParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(25) }
        glass.addView(hello)
        glass.addView(greeting)
        glass.addView(welcomeText)
        glass.addView(start, startParams)
        val glassParams = FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply {
            leftMargin = dp(22)
            rightMargin = dp(22)
        }
        intro.addView(glass, glassParams)
        root.addView(intro, FrameLayout.LayoutParams(-1, -1))
        intro.alpha = 0f
        glass.translationY = dp(22).toFloat()
        setContentView(root)

        val entrance = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(intro, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(glass, View.TRANSLATION_Y, dp(22).toFloat(), 0f)
            )
            duration = 650
        }
        entrance.start()
        start.setOnClickListener {
            start.isEnabled = false
            AnimatorSet().apply {
                playTogether(
                    ObjectAnimator.ofFloat(intro, View.ALPHA, 1f, 0f),
                    ObjectAnimator.ofFloat(glass, View.TRANSLATION_Y, 0f, dp(-18).toFloat())
                )
                duration = 350
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        root.removeView(intro)
                    }
                })
                start()
            }
        }
    }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            typeface = Typeface.create("sans-serif" + if (bold) "-medium" else "", Typeface.NORMAL)
        }

    private fun shape(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun actionButton(symbol: String, title: String, subtitle: String, action: () -> Unit): LinearLayout {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = shape(cardColor, 18)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val icon = TextView(this).apply {
            text = symbol
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = shape(Color.rgb(33, 45, 68), 13)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }
        texts.addView(label(title, 15f, Color.WHITE, true))
        val small = label(subtitle, 11f, muted)
        small.setPadding(0, dp(3), 0, 0)
        texts.addView(small)
        outer.addView(icon)
        outer.addView(texts)
        return outer
    }

    private fun matches(value: String): List<String> {
        val normalized = value.lowercase(Locale.ROOT).replace('-', ' ').replace('_', ' ')
        return markers.filter { normalized.contains(it) }
    }

    private fun scanApps() {
        findings.clear()
        val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        for (app in apps) {
            val appLabel = packageManager.getApplicationLabel(app).toString()
            if (matches(appLabel + " " + app.packageName).isNotEmpty()) {
                findings.add("Приложение: $appLabel")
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
            status.text = "Нет доступа к выбранной папке"
            return
        }
        val root = DocumentFile.fromTreeUri(this, uri) ?: return
        findings.clear()
        scanTree(root, 0)
        status.text = if (filenameQuery.isBlank()) "Проверка выбранной папки завершена" else "Поиск по названию завершён"
        filenameQuery = ""
        showResults()
    }

    private fun scanTree(dir: DocumentFile, depth: Int) {
        if (depth > 20) return
        val children = try { dir.listFiles() } catch (_: Exception) { emptyArray<DocumentFile>() }
        for (file in children) {
            val name = file.name ?: continue
            val queryMatch = filenameQuery.isNotBlank() && name.contains(filenameQuery, ignoreCase = true)
            if (queryMatch || (filenameQuery.isBlank() && matches(name).isNotEmpty())) {
                val kind = if (file.isDirectory) "Папка" else "Файл"
                findings.add("$kind: $name")
            }
            if (file.isDirectory) scanTree(file, depth + 1)
        }
    }

    private fun showResults() {
        results.removeAllViews()
        val unique = findings.distinct()
        count.text = if (unique.isEmpty()) "Совпадений по названиям читов не найдено" else "Найдено совпадений: ${unique.size}"
        if (unique.isEmpty()) {
            addResult("Ничего подозрительного не найдено", "В доступной области совпадений нет. Это не гарантирует, что устройство полностью чистое.", false)
        } else {
            unique.forEach { addResult(it, "Совпадение по названию — проверь вручную.", true) }
        }
    }

    private fun addResult(title: String, subtitle: String, warning: Boolean) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = shape(cardColor, 15)
        }
        val headline = label((if (warning) "•  " else "✓  ") + title, 14f, if (warning) Color.rgb(255, 190, 105) else Color.WHITE, true)
        item.addView(headline)
        val detail = label(subtitle, 11f, muted)
        detail.setPadding(0, dp(5), 0, 0)
        item.addView(detail)
        val params = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
        results.addView(item, params)
    }
}
