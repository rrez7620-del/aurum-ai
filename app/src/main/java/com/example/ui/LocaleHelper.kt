package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

object LocaleHelper {
    private const val PREFS = "aurum_prefs"
    private const val KEY_LANG = "app_language"

    const val LANG_EN = "en"
    const val LANG_FA = "fa"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getLanguage(context: Context): String =
        prefs(context).getString(KEY_LANG, LANG_EN) ?: LANG_EN

    fun isPersian(context: Context): Boolean = getLanguage(context) == LANG_FA

    fun setLanguage(context: Context, language: String) {
        prefs(context).edit().putString(KEY_LANG, language).apply()
    }

    fun wrap(context: Context): Context {
        val lang = getLanguage(context)
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    fun applyToActivity(activity: Activity, language: String) {
        setLanguage(activity, language)
        val locale = Locale.forLanguageTag(language)
        Locale.setDefault(locale)
        val resources = activity.resources
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
        activity.recreate()
    }

    fun toggle(activity: Activity) {
        val next = if (getLanguage(activity) == LANG_FA) LANG_EN else LANG_FA
        applyToActivity(activity, next)
    }
}
