package com.samuel.androidepy.ui

import android.graphics.Typeface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SoraPythonEditor(
    sourceCode: String,
    onSourceCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    val latestChange by rememberUpdatedState(onSourceCodeChange)
    var ready by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(context.applicationContext) {
        try {
            withContext(Dispatchers.IO) {
                SoraPythonLanguages.load(context.applicationContext.assets)
            }
            ready = true
        } catch (error: Exception) {
            loadError = error.message ?: error.javaClass.simpleName
        }
    }

    when {
        ready -> AndroidView(
            factory = { viewContext ->
                CodeEditor(viewContext).apply {
                    typefaceText = Typeface.MONOSPACE
                    setTextSize(14f)
                    tabWidth = 4
                    isLineNumberEnabled = true
                    colorScheme = TextMateColorScheme.create(ThemeRegistry.getInstance())
                    setEditorLanguage(TextMateLanguage.create("source.python", false))
                    setText(sourceCode, true, null)
                    isEditable = enabled
                    subscribeEvent(ContentChangeEvent::class.java) { _, _ ->
                        latestChange(text.toString())
                    }
                }
            },
            update = { editor ->
                editor.isEditable = enabled
                if (editor.text.toString() != sourceCode) {
                    editor.setText(sourceCode, true, null)
                }
            },
            onRelease = { editor -> editor.release() },
            modifier = modifier
        )
        loadError != null -> Column(modifier = modifier.padding(8.dp)) {
            Text(
                "Editor Sora indisponível; usando editor de compatibilidade. $loadError",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
            PythonCodeEditor(
                sourceCode,
                onSourceCodeChange,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                enabled = enabled
            )
        }
        else -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}
