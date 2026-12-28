package com.mahjongbot.app

import android.content.Context
import com.mahjongbot.core.bot.BotEngine

/** Persistent user settings (SharedPreferences). */
class BotSettings(context: Context) : BotEngine.Tuning {
    private val prefs = context.applicationContext.getSharedPreferences("bot_settings", Context.MODE_PRIVATE)

    /** Pause between two taps that are made without looking in between. */
    override var tapGapMs: Long
        get() = prefs.getLong(KEY_GAP, BotEngine.DEFAULT_TAP_GAP_MS)
        set(v) = prefs.edit().putLong(KEY_GAP, v).apply()

    override var autoRestart: Boolean
        get() = prefs.getBoolean(KEY_RESTART, true)
        set(v) = prefs.edit().putBoolean(KEY_RESTART, v).apply()

    override var useShuffle: Boolean
        get() = prefs.getBoolean(KEY_SHUFFLE, true)
        set(v) = prefs.edit().putBoolean(KEY_SHUFFLE, v).apply()

    /** Draws what was detected over the game. Costs time: it has to be hidden for every screenshot. */
    var debugOverlay: Boolean
        get() = prefs.getBoolean(KEY_DEBUG, false)
        set(v) = prefs.edit().putBoolean(KEY_DEBUG, v).apply()

    private companion object {
        const val KEY_GAP = "tap_gap_ms"
        const val KEY_RESTART = "auto_restart"
        const val KEY_SHUFFLE = "use_shuffle"
        const val KEY_DEBUG = "debug_overlay"
    }
}
