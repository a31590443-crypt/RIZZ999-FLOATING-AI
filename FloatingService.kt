package com.rizz999.floatingai

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class FloatingService : Service() {

    private lateinit var wm: WindowManager
    private var panel: View? = null
    private var bubble: View? = null

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
        return START_NOT_STICKY
    }

    private fun makeParams(w: Int, h: Int) =
        WindowManager.LayoutParams(
            w,
            h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(150)
            softInputMode =
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

    private fun showBubble() {
        if (bubble != null) return

        val b = TextView(this).apply {
            text = "♑"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(145, 0, 255))
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        b.setOnTouchListener { view, event ->
            val lp = view.layoutParams as WindowManager.LayoutParams

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()

                    if (
                        kotlin.math.abs(dx) > dp(5) ||
                        kotlin.math.abs(dy) > dp(5)
                    ) moved = true

                    lp.x = startX + dx
                    lp.y = startY + dy

                    wm.updateViewLayout(view, lp)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        bubble = null
                        wm.removeView(view)
                        showPanel()
                    }
                    true
                }

                else -> true
            }
        }

        bubble = b
        wm.addView(b, makeParams(dp(58), dp(58)))
    }

    private fun showPanel() {
        if (panel != null) return

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.rgb(20, 8, 35))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "♑ RIZZ999 AI"
            textSize = 16f
            setTextColor(Color.rgb(210, 120, 255))
        }

        val minimize = Button(this).apply {
            text = "−"
            setOnClickListener {
                closePanel()
            }
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(0, dp(44), 1f)
        )

        header.addView(
            minimize,
            LinearLayout.LayoutParams(dp(48), dp(44))
        )

        val output = TextView(this).apply {
            text = "Selamat datang! Tanyakan sesuatu atau terjemahkan teks."
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }

        val input = EditText(this).apply {
            hint = "Tulis pertanyaan atau teks..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(45, 25, 60))
        }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val ask = Button(this).apply {
            text = "TANYA AI"
            setOnClickListener {
                callGemini(input.text.toString(), output, false)
            }
        }

        val translate = Button(this).apply {
            text = "TERJEMAHKAN"
            setOnClickListener {
                callGemini(input.text.toString(), output, true)
            }
        }

        actions.addView(
            ask,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        actions.addView(
            translate,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        root.addView(header)
        root.addView(output, LinearLayout.LayoutParams(-1, dp(135)))
        root.addView(input, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(actions)

        panel = root
        wm.addView(root, makeParams(dp(315), dp(300)))

        header.setOnTouchListener(DragListener())
    }

    private inner class DragListener : View.OnTouchListener {

        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0

        override fun onTouch(
            view: View,
            event: MotionEvent
        ): Boolean {

            val lp = panel?.layoutParams
                as? WindowManager.LayoutParams ?: return false

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (event.rawX - downX).toInt()
                    lp.y = startY + (event.rawY - downY).toInt()

                    panel?.let {
                        wm.updateViewLayout(it, lp)
                    }

                    return true
                }
            }

            return event.action == MotionEvent.ACTION_UP
        }
    }

    private fun callGemini(
        prompt: String,
        output: TextView,
        translate: Boolean
    ) {

        if (prompt.isBlank()) {
            output.text = "Masukkan teks terlebih dahulu."
            return
        }

        val key = getSharedPreferences(
            "MainActivity",
            Context.MODE_PRIVATE
        ).getString("api_key", null)

        if (key.isNullOrBlank()) {
            output.text =
                "Simpan Gemini API key di aplikasi utama terlebih dahulu."
            return
        }

        output.text = "Memproses..."

        thread {
            var conn: HttpURLConnection? = null

            try {

                val instruction = if (translate) {
                    "Terjemahkan teks berikut ke Bahasa Indonesia. Berikan hasil terjemahan saja:\n"
                } else {
                    "Jelaskan pertanyaan berikut dengan ringkas dan mudah dipahami:\n"
                }

                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(
                                JSONObject().put(
                                    "text",
                                    instruction + prompt
                                )
                            )
                        )
                    )
                )

                val url = URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$key"
                )

                conn = url.openConnection() as HttpURLConnection

                conn.requestMethod = "POST"
                conn.connectTimeout = 20000
                conn.readTimeout = 30000

                conn.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                conn.doOutput = true

                conn.outputStream.use {
                    it.write(body.toString().toByteArray(Charsets.UTF_8))
                }

                val stream =
                    if (conn.responseCode in 200..299)
                        conn.inputStream
                    else
                        conn.errorStream

                val response = stream.bufferedReader().use {
                    it.readText()
                }

                val json = JSONObject(response)

                val answer = json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?: json.optJSONObject("error")
                        ?.optString("message")
                    ?: "Jawaban tidak tersedia."

                output.post {
                    output.text = answer
                }

            } catch (e: Exception) {

                output.post {
                    output.text = "Gagal terhubung: ${e.message}"
                }

            } finally {
                conn?.disconnect()
            }
        }
    }

    private fun closePanel() {
        panel?.let {
            wm.removeView(it)
        }

        panel = null
        showBubble()
    }

    override fun onDestroy() {
        panel?.let {
            wm.removeView(it)
        }

        bubble?.let {
            wm.removeView(it)
        }

        panel = null
        bubble = null

        super.onDestroy()
    }
}
