package com.kamus.notif

import android.content.Context
import android.graphics.Color

object Prefs {
    data class Style(
        val durationMs: Int,
        val textSp: Int,
        val textColor: Int,
        val bgColor: Int,
        val bgOpacity: Int,     // 20..100 (persen)
        val radiusDp: Int,
        val font: Int,          // 0 sans, 1 serif, 2 mono, 3 sans tebal
        val position: Int,      // 0 bawah, 1 tengah, 2 atas
        val showTitle: Boolean,
        val effect: Int,        // 0 tanpa, 1 outline, 2 bayangan, 3 keduanya
        val outlineDp: Int,
        val outlineColor: Int,
        val shadowDp: Int,
        val mode: Int,          // 0 offline, 1 online, 2 gabungan
        val order: Int,         // indeks urutan sumber online
        val underline: Boolean, // garis bawah untuk hasil online
        val showSource: Boolean, // tampilkan "via ..." untuk hasil online
        val clipEnabled: Boolean, // terjemahkan teks tersalin/terpilih tanpa keyboard
        val clipMaxWords: Int,    // maksimal kata agar dianggap kata yang dicari
        val clipMaxAgeSec: Int    // teks tersalin dianggap baru kalau disalin dalam N detik
    )

    private fun sp(c: Context) =
        c.getSharedPreferences("kamus_prefs_v2", Context.MODE_PRIVATE)

    fun load(c: Context): Style {
        val p = sp(c)
        return Style(
            durationMs = p.getInt("dur", 5000),
            textSp = p.getInt("size", 20),
            textColor = p.getInt("tc", Color.WHITE),
            bgColor = p.getInt("bc", 0xFF4CAF50.toInt()),
            bgOpacity = p.getInt("op", 100),
            radiusDp = p.getInt("rad", 33),
            font = p.getInt("font", 3),
            position = p.getInt("pos", 1),
            showTitle = p.getBoolean("title", false),
            effect = p.getInt("fx", 1),
            outlineDp = p.getInt("ow", 4),
            outlineColor = p.getInt("oc", Color.BLACK),
            shadowDp = p.getInt("sr", 4),
            mode = p.getInt("mode", 1),
            order = p.getInt("order", 0),
            underline = p.getBoolean("ul", false),
            showSource = p.getBoolean("src", false),
            clipEnabled = p.getBoolean("clip", true),
            clipMaxWords = p.getInt("cw", 3),
            clipMaxAgeSec = p.getInt("ca", 120)
        )
    }

    fun save(c: Context, s: Style) {
        sp(c).edit()
            .putInt("dur", s.durationMs)
            .putInt("size", s.textSp)
            .putInt("tc", s.textColor)
            .putInt("bc", s.bgColor)
            .putInt("op", s.bgOpacity)
            .putInt("rad", s.radiusDp)
            .putInt("font", s.font)
            .putInt("pos", s.position)
            .putBoolean("title", s.showTitle)
            .putInt("fx", s.effect)
            .putInt("ow", s.outlineDp)
            .putInt("oc", s.outlineColor)
            .putInt("sr", s.shadowDp)
            .putInt("mode", s.mode)
            .putInt("order", s.order)
            .putBoolean("ul", s.underline)
            .putBoolean("src", s.showSource)
            .putBoolean("clip", s.clipEnabled)
            .putInt("cw", s.clipMaxWords)
            .putInt("ca", s.clipMaxAgeSec)
            .apply()
    }

    /** Penanda teks tersalin yang sudah diterjemahkan, supaya ketukan berikutnya membuka keyboard. */
    fun lastClip(c: Context): String = sp(c).getString("last_clip", "") ?: ""

    fun setLastClip(c: Context, key: String) {
        sp(c).edit().putString("last_clip", key).apply()
    }
}
