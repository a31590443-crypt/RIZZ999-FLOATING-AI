package com.rizz999.floatingai

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(30), dp(22), dp(22))
            setBackgroundColor(Color.rgb(12, 5, 22))
        }

        val title = TextView(this).apply {
            text = "♑ RIZZ999 FLOATING AI"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(205, 115, 255))
        }

        val subtitle = TextView(this).apply {
            text = "NEON PURPLE • AI ASSISTANT"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val label = TextView(this).apply {
            text = "Gemini API key"
            setTextColor(Color.WHITE)
            setPadding(0, dp(24), 0, dp(6))
        }

        val apiKey = EditText(this).apply {
            hint = "Tempel Gemini API key"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(43, 25, 57))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setText(getPreferences(0).getString("api_key", ""))
        }

        val save = Button(this).apply {
            text = "SIMPAN API KEY"

            setOnClickListener {
                getPreferences(0).edit()
                    .putString("api_key", apiKey.text.toString().trim())
                    .apply()

                Toast.makeText(
                    this@MainActivity,
                    "API key tersimpan",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val start = Button(this).apply {
            text = "AKTIFKAN FLOATING PANEL"

            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {

                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )

                } else {
                    startService(
                        Intent(
                            this@MainActivity,
                            FloatingService::class.java
                        )
                    )
                }
            }
        }

        val note = TextView(this).apply {
            text = "Fitur: floating bubble, panel geser, AI chat, dan penerjemah. Izin tampil di atas aplikasi lain diperlukan."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(20), 0, 0)
        }

        listOf(
            title,
            subtitle,
            label,
            apiKey,
            save,
            start,
            note
        ).forEach { view ->

            root.addView(
                view,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    if (view === apiKey)
                        dp(52)
                    else
                        LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(9)
                }
            )
        }

        setContentView(
            ScrollView(this).apply {
                addView(root)
            }
        )
    }
}
