package com.screenmasjid

import android.content.Context
import android.provider.Settings
import kotlin.math.abs

private const val EARLIEST = 1_767_225_600_000L // 1 Jan 2026; jam di bawah ini pasti salah

// Aplikasi tidak bisa mengubah jam sistem, jadi yang disimpan hanya selisihnya terhadap jam HP.
class Clock(private val context: Context) {
    private val prefs = context.getSharedPreferences("clock", Context.MODE_PRIVATE)

    // shortcut: "boot_count" baru ada di Android 7; di bawahnya selisih lama tetap dipakai setelah restart.
    private fun boot() = Settings.Global.getInt(context.contentResolver, "boot_count", 0)

    @Synchronized
    fun sync(phoneMillis: Long) {
        val diff = phoneMillis - System.currentTimeMillis()
        prefs.edit()
            .putLong("offset", if (abs(diff) > 30_000) diff else 0)
            .putInt("boot", boot())
            .putLong("lastSeen", phoneMillis)
            .apply()
    }

    // Jam sistem baru saja diatur (misalnya dari internet), selisih lama tidak berlaku lagi.
    @Synchronized
    fun systemTimeChanged() {
        prefs.edit().remove("offset").remove("lastSeen").apply()
    }

    /** Mengembalikan (selisih milidetik, apakah jam diragukan). */
    @Synchronized
    fun read(): Pair<Long, Boolean> {
        val stored = prefs.getLong("offset", 0)
        val stale = stored != 0L && prefs.getInt("boot", 0) != boot()
        val offset = if (stale) 0L else stored
        val now = System.currentTimeMillis() + offset
        val lastSeen = prefs.getLong("lastSeen", 0)
        // Jam mundur dari yang terakhir terlihat = kemungkinan reset setelah listrik mati.
        val doubt = stale || now < EARLIEST || now < lastSeen - 5 * 60_000
        if (!doubt && abs(now - lastSeen) > 60_000) prefs.edit().putLong("lastSeen", now).apply()
        return offset to doubt
    }
}
