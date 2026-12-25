package com.browknow.launcher.platform

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLanguageMode(val id: String, val labelEs: String, val labelEn: String) {
    AUTO("auto", "Automático (Sistema)", "Automatic (System)"),
    ES("es", "Español", "Spanish"),
    EN("en", "Inglés", "English");

    companion object {
        fun fromId(raw: String?): AppLanguageMode = when (raw?.lowercase()) {
            "es" -> ES
            "en" -> EN
            else -> AUTO
        }
    }
}

enum class ResolvedLanguage {
    ES,
    EN
}

val LocalResolvedLanguage = compositionLocalOf { ResolvedLanguage.ES }

/**
 * Runtime localization engine supporting:
 * - Automatic detection from Android system configuration / Locale
 * - Instant user override persisted in SharedPreferences (Auto / Spanish / English)
 */
object AppI18n {
    private const val PREFS = "browknow_i18n_prefs"
    private const val KEY_MODE = "language_mode"

    private val _mode = MutableStateFlow(AppLanguageMode.AUTO)
    val languageMode: StateFlow<AppLanguageMode> = _mode.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val saved = context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_MODE, AppLanguageMode.AUTO.id)
            _mode.value = AppLanguageMode.fromId(saved)
            initialized = true
        }
    }

    fun setMode(context: Context, mode: AppLanguageMode) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, mode.id)
            .apply()
        _mode.value = mode
        initialized = true
        BrowKnowQuickWidgetProvider.refreshAll(context.applicationContext)
    }

    fun systemLocale(context: Context? = null): Locale {
        if (context != null) {
            val cfg: Configuration = context.resources.configuration
            val loc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                if (!cfg.locales.isEmpty) cfg.locales[0] else Locale.getDefault()
            } else {
                @Suppress("DEPRECATION")
                cfg.locale ?: Locale.getDefault()
            }
            if (loc != null) return loc
        }
        return Locale.getDefault()
    }

    fun resolveLanguage(
        mode: AppLanguageMode = _mode.value,
        locale: Locale = Locale.getDefault()
    ): ResolvedLanguage = when (mode) {
        AppLanguageMode.ES -> ResolvedLanguage.ES
        AppLanguageMode.EN -> ResolvedLanguage.EN
        AppLanguageMode.AUTO -> {
            if (locale.language.lowercase(Locale.ROOT).startsWith("es")) ResolvedLanguage.ES
            else ResolvedLanguage.EN
        }
    }

    fun currentResolvedLanguage(context: Context? = null): ResolvedLanguage {
        if (context != null) init(context)
        return resolveLanguage(_mode.value, systemLocale(context))
    }

    fun localeFor(lang: ResolvedLanguage): Locale = when (lang) {
        ResolvedLanguage.ES -> Locale.forLanguageTag("es-ES")
        ResolvedLanguage.EN -> Locale.US
    }

    fun tr(text: String, lang: ResolvedLanguage = resolveLanguage()): String =
        AppTranslations.translate(text, lang)

    fun tr(context: Context, text: String): String =
        tr(text, currentResolvedLanguage(context))

    fun t(es: String, en: String, lang: ResolvedLanguage = resolveLanguage()): String =
        if (lang == ResolvedLanguage.EN) en else es
}

@Composable
fun bkStr(es: String, en: String? = null): String {
    val lang = LocalResolvedLanguage.current
    return if (en != null && lang == ResolvedLanguage.EN) en else AppI18n.tr(es, lang)
}
