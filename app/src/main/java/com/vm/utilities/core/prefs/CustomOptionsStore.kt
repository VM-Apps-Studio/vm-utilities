package com.vm.utilities.core.prefs

import android.content.Context
import org.json.JSONArray

/**
 * Lightweight persistent store for user-customizable chip lists (presets, custom categories,
 * payment modes, reusable custom slots). Zero DB migration required.
 */
object CustomOptionsStore {
    private const val PREFS_NAME = "vm_custom_options"

    const val KEY_HABIT_SUGGESTIONS = "habit_suggestions"
    const val KEY_HABIT_CUSTOM_SLOTS = "habit_custom_slots"
    const val KEY_EXPENSE_CUSTOM_CATEGORIES = "expense_custom_categories"
    const val KEY_EXPENSE_CUSTOM_MODES = "expense_custom_modes"
    const val KEY_FUEL_CUSTOM_TYPES = "fuel_custom_types"
    const val KEY_VEHICLE_CUSTOM_TYPES = "vehicle_custom_types"
    const val KEY_SERVICE_CUSTOM_TYPES = "service_custom_types"
    const val KEY_SERVICE_KM_INTERVALS = "service_km_intervals"
    const val KEY_FUEL_QUICK_AMOUNTS = "fuel_quick_amounts"
    const val KEY_FUEL_QUICK_RATES = "fuel_quick_rates"
    const val KEY_SERVICE_TAG_STYLE = "service_tag_style"
    const val KEY_SUB_CATEGORIES = "sub_custom_categories"
    const val KEY_SUB_PAYMENT_METHODS = "sub_custom_payment_methods"
    const val KEY_CALC_FAVORITES = "calc_favorites"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getList(context: Context, key: String, defaults: List<String> = emptyList()): List<String> {
        val raw = prefs(context).getString(key, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(defaults)
    }

    private fun saveList(context: Context, key: String, items: List<String>) {
        val arr = JSONArray()
        items.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.forEach {
            arr.put(it)
        }
        prefs(context).edit().putString(key, arr.toString()).apply()
    }

    fun add(context: Context, key: String, value: String, defaults: List<String> = emptyList()): List<String> {
        val clean = value.trim()
        if (clean.isEmpty()) return getList(context, key, defaults)
        val current = getList(context, key, defaults).toMutableList()
        if (current.none { it.equals(clean, ignoreCase = true) }) {
            current.add(clean)
            saveList(context, key, current)
        }
        return current
    }

    fun rename(
        context: Context,
        key: String,
        oldValue: String,
        newValue: String,
        defaults: List<String> = emptyList()
    ): List<String> {
        val clean = newValue.trim()
        if (clean.isEmpty()) return getList(context, key, defaults)
        val current = getList(context, key, defaults).toMutableList()
        val idx = current.indexOfFirst { it == oldValue }
        if (idx >= 0) {
            current[idx] = clean
            saveList(context, key, current)
        }
        return current
    }

    fun delete(context: Context, key: String, value: String, defaults: List<String> = emptyList()): List<String> {
        val current = getList(context, key, defaults).filterNot { it == value }
        saveList(context, key, current)
        return current
    }

    fun reset(context: Context, key: String, defaults: List<String> = emptyList()): List<String> {
        prefs(context).edit().remove(key).apply()
        return defaults
    }
}
