package com.example.data.local

import android.content.Context
import com.example.data.model.AppLanguage
import com.example.data.model.Currency

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("floussi_prefs", Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, "EN"))
    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun getCurrency(): Currency = Currency.fromCode(prefs.getString(KEY_CURRENCY, "MAD"))
    fun setCurrency(currency: Currency) {
        prefs.edit().putString(KEY_CURRENCY, currency.code).apply()
    }

    companion object {
        private const val KEY_LANGUAGE = "language"
        private const val KEY_CURRENCY = "currency"
    }
}
