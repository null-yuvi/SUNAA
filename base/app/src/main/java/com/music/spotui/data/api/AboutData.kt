package com.music.spotui.data.api

import android.content.Context
import app.myspoti.engine.R
import com.music.spotui.ui.immersive.archivetune.settings.AboutDependencyLicenseUiModel
import com.music.spotui.ui.immersive.archivetune.settings.AboutTranslationContributorUiModel
import org.json.JSONArray

/**
 * The data behind the SUNAA About page dialogs: the languages the app is translated into,
 * and its dependency licenses. Kept apart from the page so the page stays a transplant.
 * No network: both lists are local to the app.
 */
internal object AboutData {
    fun translationCredits(context: Context): List<AboutTranslationContributorUiModel> {
        val languages = listOf(
            "English" to "SUNAA contributors",
            "Deutsch" to "Community translators",
            "Français" to "Community translators",
            "Italiano" to "Community translators",
            "Português" to "Community translators",
            "Русский" to "Community translators",
            "Español" to "Community translators",
            "Türkçe" to "Community translators",
            "Ελληνικά" to "Community translators",
            "Bahasa Indonesia" to "Community translators",
            "中文" to "Community translators",
            "한국어" to "Community translators",
        )
        return languages.map { (language, contributors) -> AboutTranslationContributorUiModel(language, contributors) }
    }

    fun dependencyLicenses(context: Context): List<AboutDependencyLicenseUiModel> {
        val raw = runCatching {
            context.assets.open("licenses.json").bufferedReader().use { it.readText() }
        }.getOrNull()
        if (raw != null) {
            val array = runCatching { JSONArray(raw) }.getOrNull()
            if (array != null) {
                val out = mutableListOf<AboutDependencyLicenseUiModel>()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val name = item.optString("name").takeIf { it.isNotBlank() } ?: continue
                    out += AboutDependencyLicenseUiModel(name, item.optString("version").takeIf { it.isNotBlank() }, item.optString("licenses").takeIf { it.isNotBlank() })
                }
                if (out.isNotEmpty()) return out
            }
        }
        return listOf(
            AboutDependencyLicenseUiModel("SUNAA", app.myspoti.engine.BuildConfig.VERSION_NAME, "GPL-3.0"),
            AboutDependencyLicenseUiModel("Jetpack Compose", "", "Apache-2.0"),
            AboutDependencyLicenseUiModel("Kotlin", "", "Apache-2.0"),
            AboutDependencyLicenseUiModel("OkHttp", "", "Apache-2.0"),
            AboutDependencyLicenseUiModel("Glide", "", "Apache-2.0, BSD, MIT"),
        )
    }

}
