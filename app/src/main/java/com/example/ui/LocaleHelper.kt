package com.example.ui

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.data.AppLanguage
import java.util.Locale

val LocalLocalizedResources = staticCompositionLocalOf<Resources?> { null }

object LocaleHelper {
    fun localeFor(language: AppLanguage?): Locale {
        return when (language) {
            AppLanguage.FRENCH -> Locale.FRENCH
            AppLanguage.ENGLISH -> Locale.ENGLISH
            null -> Locale.getDefault()
        }
    }

    fun resourcesFor(base: Context, language: AppLanguage?): Resources {
        if (language == null) return base.resources
        return try {
            val locale = localeFor(language)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            base.applicationContext.createConfigurationContext(config).resources
        } catch (_: Exception) {
            base.resources
        }
    }

    fun wrapContext(base: Context, language: AppLanguage): Context {
        return try {
            val locale = localeFor(language)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            base.applicationContext.createConfigurationContext(config)
        } catch (_: Exception) {
            base
        }
    }
}

@Composable
@ReadOnlyComposable
fun appString(@StringRes id: Int): String {
    val resources = LocalLocalizedResources.current ?: LocalContext.current.resources
    return resources.getString(id)
}

@Composable
@ReadOnlyComposable
fun appString(@StringRes id: Int, vararg formatArgs: Any): String {
    val resources = LocalLocalizedResources.current ?: LocalContext.current.resources
    return resources.getString(id, *formatArgs)
}
