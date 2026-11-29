package com.samuel.androidepy.ui

import android.content.res.AssetManager
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import org.eclipse.tm4e.core.registry.IThemeSource

/** Adapted from My-CT IdeLanguages.kt (Apache-2.0); modified for Python-only loading and the Androide PY theme. */
internal object SoraPythonLanguages {
    @Volatile private var loaded = false

    @Synchronized
    fun load(assets: AssetManager) {
        if (loaded) return
        FileProviderRegistry.getInstance().addFileProvider(AssetsFileResolver(assets))
        val themes = ThemeRegistry.getInstance()
        assets.open("ide/theme.json").use { input ->
            themes.loadTheme(
                ThemeModel(IThemeSource.fromInputStream(input, "theme.json", null), "androidepy")
                    .apply { isDark = true }
            )
        }
        themes.setTheme("androidepy")
        GrammarRegistry.getInstance().loadGrammars("ide/languages.json")
        loaded = true
    }
}
