package app.maket.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AppLanguage { EN, RU }

/** App language. English by default (like Figma), Russian can be chosen in Settings. */
object I18n {
    var language by mutableStateOf(AppLanguage.EN)
    val ru: Boolean get() = language == AppLanguage.RU
}

/** Picks the string for the current language. Reading it in composition subscribes to language changes. */
fun tr(en: String, ru: String): String = if (I18n.ru) ru else en
