package com.kamus.notif

import android.app.Activity
import android.content.ClipboardManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout

/**
 * Kalau ada teks tersalin/terpilih yang pendek -> langsung diterjemahkan, tanpa keyboard.
 * Kalau tidak -> kolom kosong di atas keyboard. Enter -> hasil tampil sebagai toast.
 */
class InputActivity : Activity() {

    private lateinit var root: FrameLayout
    private lateinit var et: EditText
    private var decided = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext
        Thread { Dict.get(app) }.start() // muat kamus selagi menunggu

        val d = resources.displayMetrics.density

        root = FrameLayout(this)
        root.setOnClickListener { finish() } // ketuk di luar kolom = tutup
        root.visibility = View.INVISIBLE      // tampil hanya jika tidak ada teks tersalin

        et = EditText(this).apply {
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            textSize = 18f
            val night = (resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
            setTextColor(if (night) Color.WHITE else Color.BLACK)
            background = ColorDrawable(if (night) 0xFF2B2B2B.toInt() else 0xFFF1F3F9.toInt())
            setPadding((16 * d).toInt(), (14 * d).toInt(), (16 * d).toInt(), (14 * d).toInt())
        }
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        )
        root.addView(et, lp)
        setContentView(root)

        et.setOnEditorActionListener { v, _, _ ->
            val q = v.text.toString().trim()
            if (q.isNotEmpty()) Thread { Lookup.run(app, q) }.start()
            finish()
            true
        }
    }

    // Clipboard hanya bisa dibaca saat jendela ini sudah fokus (aturan Android 10+).
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || decided) return
        decided = true
        val text = directText()
        if (text != null) {
            val app = applicationContext
            Thread { Lookup.run(app, text) }.start()
            finish()
        } else {
            showInput()
        }
    }

    private fun showInput() {
        root.visibility = View.VISIBLE
        et.requestFocus()
        et.post {
            getSystemService(InputMethodManager::class.java)
                .showSoftInput(et, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    // ---------- teks langsung ----------

    private fun clean(s: String): String =
        s.trim { it.isWhitespace() || it in ",.;:!?\"'()[]{}“”‘’" }

    private fun wordsOk(s: String, max: Int): Boolean {
        val n = s.split(Regex("\\s+")).count { it.isNotEmpty() }
        return n in 1..max
    }

    private fun directText(): String? {
        val st = Prefs.load(this)
        if (!st.clipEnabled) return null

        // 1) teks yang sedang disorot (dari gestur asisten), kalau terbaca
        intent.getStringExtra("sel")?.let {
            val c = clean(it)
            if (wordsOk(c, st.clipMaxWords)) return c
        }

        // 2) teks tersalin
        val cm = getSystemService(ClipboardManager::class.java) ?: return null
        val clip = try {
            cm.primaryClip
        } catch (_: Exception) {
            null
        } ?: return null
        if (clip.itemCount == 0) return null
        val raw = clip.getItemAt(0).coerceToText(this)?.toString() ?: return null

        val ts = if (Build.VERSION.SDK_INT >= 26) cm.primaryClipDescription?.timestamp ?: 0L else 0L
        if (ts > 0 && st.clipMaxAgeSec > 0 &&
            System.currentTimeMillis() - ts > st.clipMaxAgeSec * 1000L
        ) return null

        val c = clean(raw)
        if (!wordsOk(c, st.clipMaxWords)) return null

        val key = "$ts:${raw.hashCode()}"
        if (key == Prefs.lastClip(this)) return null // sudah pernah diterjemahkan
        Prefs.setLastClip(this, key)
        return c
    }

    override fun onStop() {
        super.onStop()
        if (!isFinishing) finish()
    }
}
