package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight SharedPreferences store for SkyWave's 40-Feature Liquid Glass Lab.
 * Keeps every toggle & preference persisted locally across restarts with instant StateFlow updates.
 */
object SkyWaveExtrasPrefs {
    private const val PREFS = "skywave_glass_lab_40"

    private val _toggles = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val toggles: StateFlow<Map<String, Boolean>> = _toggles.asStateFlow()

    private val _dailyGoalMin = MutableStateFlow(45)
    val dailyGoalMin: StateFlow<Int> = _dailyGoalMin.asStateFlow()

    private val _audioBalance = MutableStateFlow(0f) // -1f L .. 0f center .. +1f R
    val audioBalance: StateFlow<Float> = _audioBalance.asStateFlow()

    private val _ambientDim = MutableStateFlow(0f)
    val ambientDim: StateFlow<Float> = _ambientDim.asStateFlow()

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val map = mutableMapOf<String, Boolean>()
        sp.all.forEach { (k, v) ->
            if (v is Boolean) map[k] = v
        }
        _toggles.value = map
        _dailyGoalMin.value = sp.getInt("daily_goal_min", 45)
        _audioBalance.value = sp.getFloat("audio_balance", 0f)
        _ambientDim.value = sp.getFloat("ambient_dim", 0f)
    }

    fun isEnabled(key: String, default: Boolean = true): Boolean = _toggles.value[key] ?: default

    fun setToggle(context: Context, key: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(key, enabled).apply()
        _toggles.value = _toggles.value + (key to enabled)
    }

    fun setDailyGoalMin(context: Context, min: Int) {
        val clamped = min.coerceIn(10, 300)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("daily_goal_min", clamped).apply()
        _dailyGoalMin.value = clamped
    }

    fun setAudioBalance(context: Context, value: Float) {
        val clamped = value.coerceIn(-1f, 1f)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat("audio_balance", clamped).apply()
        _audioBalance.value = clamped
    }

    fun setAmbientDim(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 0.7f)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat("ambient_dim", clamped).apply()
        _ambientDim.value = clamped
    }

    fun resetAll(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        _toggles.value = emptyMap()
        _dailyGoalMin.value = 45
        _audioBalance.value = 0f
        _ambientDim.value = 0f
    }
}
