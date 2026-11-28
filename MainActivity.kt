package com.axiom.hzbooster

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.view.WindowManager
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var choices: LinearLayout
    private var selectedRate: Float? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 12, 24)
        window.navigationBarColor = Color.rgb(8, 12, 24)
        buildUi()
        refreshDisplayInfo()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(8, 12, 24)) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 34, 24, 28)
        }

        val title = TextView(this).apply {
            text = "HZ BOOSTER PRO"
            textSize = 26f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        page.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "DISPLAY REFRESH RATE CONTROL"
            textSize = 11f
            setTextColor(Color.rgb(0, 210, 255))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }
        page.addView(subtitle, matchWrap())

        status = TextView(this).apply {
            textSize = 34f
            setTextColor(Color.rgb(0, 230, 170))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 4)
        }
        page.addView(status, matchWrap())

        details = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 22)
        }
        page.addView(details, matchWrap())

        val heading = TextView(this).apply {
            text = "YENİLEME HIZI PROFİLİ"
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 12, 0, 12)
        }
        page.addView(heading, matchWrap())

        choices = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        page.addView(choices, matchWrap())

        val refresh = makeButton("EKRAN BİLGİSİNİ YENİLE") { refreshDisplayInfo() }
        page.addView(refresh, matchWrap())

        val settings = makeButton("ANDROID EKRAN AYARLARINI AÇ") {
            startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
        }
        page.addView(settings, matchWrap())

        val note = TextView(this).apply {
            text = "Not: Uygulama yalnızca telefonun ekran donanımının ve Android sisteminin bildirdiği modları sunar. 144 Hz donanım tarafından desteklenmiyorsa etkinleştirilemez. Bazı üreticiler yenileme hızı ayarlarının değiştirilmesini yalnızca kendi sistem arayüzlerine bırakabilir."
            textSize = 12f
            setTextColor(Color.rgb(170, 180, 195))
            setPadding(4, 22, 4, 0)
        }
        page.addView(note, matchWrap())

        scroll.addView(page)
        setContentView(scroll)
    }

    private fun refreshDisplayInfo() {
        val modes = windowManager.defaultDisplay.supportedModes
        val rates = modes.map { it.refreshRate }
            .filter { it >= 30f && it <= 144f }
            .distinctBy { (it * 10).toInt() }
            .sorted()

        val current = if (android.os.Build.VERSION.SDK_INT >= 23) {
            windowManager.defaultDisplay.mode.refreshRate
        } else 0f

        status.text = String.format(Locale.US, "%.0f Hz", current)
        details.text = "Şu an bildirilen ekran modu • Maksimum: " +
            (rates.maxOrNull()?.let { String.format(Locale.US, "%.0f Hz", it) } ?: "bilinmiyor")

        choices.removeAllViews()
        val presets = listOf(60f, 90f, 120f, 144f)
        presets.forEach { preset ->
            val supported = rates.any { kotlin.math.abs(it - preset) < 1.5f }
            val button = makeButton(
                if (supported) "${preset.toInt()} Hz  •  DESTEKLENİYOR"
                else "${preset.toInt()} Hz  •  DESTEKLENMİYOR"
            ) {
                if (!supported) {
                    status.text = "DESTEKLENMİYOR"
                    details.text = "${preset.toInt()} Hz bu ekranın desteklenen modları arasında görünmüyor."
                } else {
                    applyRate(preset)
                }
            }
            button.alpha = if (supported) 1f else 0.45f
            choices.addView(button, matchWrap())
        }
    }

    private fun applyRate(rate: Float) {
        if (!Settings.System.canWrite(this)) {
            selectedRate = rate
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
            status.text = "İZİN GEREKLİ"
            details.text = "Android ayar iznini açtıktan sonra seçimi yeniden uygula."
            return
        }

        // Best-effort: Android/OEM builds may ignore these system keys.
        val peakOk = runCatching {
            Settings.System.putFloat(contentResolver, "peak_refresh_rate", rate)
        }.getOrDefault(false)
        val minOk = runCatching {
            Settings.System.putFloat(contentResolver, "min_refresh_rate", rate)
        }.getOrDefault(false)

        status.text = "İSTEK GÖNDERİLDİ"
        details.text = if (peakOk || minOk) {
            "Sistem ayarına ${rate.toInt()} Hz isteği gönderildi. Gerçek modu doğrulamak için ekran bilgisini yenile."
        } else {
            "Bu üretici Android ayarından değiştirmeye izin vermiyor. Sistem ekran ayarlarını kullan."
        }
        refreshDisplayInfo()
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(24, 48, 78))
        setOnClickListener { action() }
        val p = (12 * resources.displayMetrics.density).toInt()
        setPadding(p, p, p, p)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply {
        bottomMargin = (9 * resources.displayMetrics.density).toInt()
    }
}
