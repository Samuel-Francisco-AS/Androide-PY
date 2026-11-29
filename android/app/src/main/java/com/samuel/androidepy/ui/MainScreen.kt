package com.samuel.androidepy.ui

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.samuel.androidepy.AndroidePyApplication
import com.samuel.androidepy.accessibility.AccessibilityStatus
import com.samuel.androidepy.data.ScriptEntity
import com.samuel.androidepy.execution.ScriptExecutionRequest
import com.samuel.androidepy.execution.ScriptParameterResolver
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import org.json.JSONArray

private const val MAX_SCRIPT_BYTES = 1_048_576

@Composable
fun WorkspaceScreen(application: AndroidePyApplication, editorRequestKey: Int = 0) {
    val repository = application.scriptRepository
    val executionRepository = application.scriptExecutionRepository
    val executor = application.scriptExecutor
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scripts by repository.observeAll().collectAsState(initial = emptyList())
    val accessibilityStatus by application.accessibilityGateway.status.collectAsState()
    val accessibilitySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        application.accessibilityGateway.refreshStatus()
    }

    LaunchedEffect(application.accessibilityGateway) {
        application.accessibilityGateway.refreshStatus()
    }

    var selectedScriptId by rememberSaveable { mutableStateOf<String?>(null) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<ScriptEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newScriptName by remember { mutableStateOf("") }
    var pendingExport by remember { mutableStateOf("") }
    var exportName by remember { mutableStateOf("script.py") }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val fileName = withContext(Dispatchers.IO) {
                        queryDisplayName(context, uri)
                            ?: uri.lastPathSegment?.substringAfterLast('/')
                            ?: "script.py"
                    }
                    require(fileName.endsWith(".py", ignoreCase = true)) {
                        "Selecione um arquivo com extensão .py."
                    }
                    val source = withContext(Dispatchers.IO) { readUtf8Script(context, uri) }
                    val imported = withContext(Dispatchers.IO) {
                        repository.create(
                            name = fileName.substringBeforeLast('.').takeIf { it.isNotBlank() } ?: "Script importado",
                            sourceCode = source,
                            description = "Importado de arquivo Python"
                        )
                    }
                    selectedScriptId = imported.id
                    feedback = "Script importado. Revise o código antes de executar."
                    errorMessage = ""
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    errorMessage = error.message ?: "Não foi possível importar o arquivo."
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-python")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(pendingExport.toByteArray(StandardCharsets.UTF_8))
                        } ?: error("Não foi possível abrir o destino para exportação.")
                    }
                    feedback = "Arquivo Python exportado."
                    errorMessage = ""
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    errorMessage = error.message ?: "Não foi possível exportar o script."
                }
            }
        }
    }

    LaunchedEffect(executor, executionRepository) {
        executor.updates.collect { update ->
            try {
                withContext(Dispatchers.IO) { executionRepository.recordUpdate(update) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("AndroidePY.History", "Unable to persist execution update ${update.executionId}", error)
            }
        }
    }

    LaunchedEffect(repository) {
        initialized = true
    }

    LaunchedEffect(editorRequestKey, scripts) {
        if (editorRequestKey > 0 && selectedScriptId == null) {
            selectedScriptId = scripts.firstOrNull()?.id
            if (selectedScriptId == null) {
                feedback = "Crie ou importe um script antes de abrir o editor."
            }
        }
    }

    LaunchedEffect(scripts, initialized) {
        if (initialized && selectedScriptId != null && scripts.isNotEmpty() &&
            scripts.none { it.id == selectedScriptId }
        ) {
            selectedScriptId = scripts.firstOrNull()?.id
        }
    }

    val selectedScript = scripts.firstOrNull { it.id == selectedScriptId }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (selectedScript == null) {
            LibraryScreen(
                scripts = scripts,
                accessibilityStatus = accessibilityStatus,
                onOpenAccessibilitySettings = {
                    accessibilitySettingsLauncher.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                feedback = feedback,
                errorMessage = errorMessage,
                onCreate = {
                    newScriptName = ""
                    showCreateDialog = true
                },
                onImport = { importLauncher.launch(arrayOf("text/x-python", "text/plain")) },
                onOpen = { selectedScriptId = it },
                onDuplicate = { script ->
                    scope.launch {
                        try {
                            val copy = withContext(Dispatchers.IO) { repository.duplicate(script.id) }
                            feedback = "Script duplicado."
                            selectedScriptId = copy.id
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "Não foi possível duplicar o script."
                        }
                    }
                },
                onExport = { script ->
                    pendingExport = script.sourceCode
                    exportName = safePythonFilename(script.name)
                    exportLauncher.launch(exportName)
                },
                onDelete = { pendingDelete = it }
            )
        } else {
            ScriptEditorScreen(
                script = selectedScript,
                repository = repository,
                executionRepository = executionRepository,
                executor = executor,
                onBack = {
                    selectedScriptId = null
                    feedback = ""
                    errorMessage = ""
                },
                onExport = {
                    pendingExport = it.sourceCode
                    exportName = safePythonFilename(it.name)
                    exportLauncher.launch(exportName)
                },
                feedback = feedback,
                errorMessage = errorMessage,
                onFeedback = { feedback = it; errorMessage = "" },
                onError = { errorMessage = it; feedback = "" }
            )
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Novo script") },
            text = {
                OutlinedTextField(
                    value = newScriptName,
                    onValueChange = { newScriptName = it },
                    label = { Text("Nome do script") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newScriptName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            try {
                                val created = withContext(Dispatchers.IO) {
                                    repository.create(newScriptName.trim())
                                }
                                selectedScriptId = created.id
                                feedback = ""
                                errorMessage = ""
                                showCreateDialog = false
                            } catch (error: Exception) {
                                errorMessage = error.message ?: "Não foi possível criar o script."
                            }
                        }
                    }
                ) { Text("Criar e abrir") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            }
        )
    }

    pendingDelete?.let { script ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir script?") },
            text = {
                Text("“${script.name}” será removido da biblioteca e suas versões serão apagadas. O histórico de execuções será preservado.")
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { repository.delete(script.id) }
                            feedback = "Script excluído."
                            errorMessage = ""
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "Não foi possível excluir o script."
                        } finally {
                            pendingDelete = null
                        }
                    }
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun AccessibilitySettingsCard(
    status: AccessibilityStatus,
    onOpenSettings: () -> Unit
) {
    val (statusTitle, statusDescription) = when (status) {
        AccessibilityStatus.NOT_ENABLED -> "Não habilitado" to
            "O serviço ainda não foi autorizado nas configurações do Android."
        AccessibilityStatus.DISCONNECTED -> "Habilitado, mas desconectado" to
            "A autorização está ativa, mas o Android ainda não conectou o serviço ou ele foi interrompido."
        AccessibilityStatus.CONNECTED -> "Conectado" to
            "O Android conectou o serviço. As operações de automação ainda não estão disponíveis nesta etapa."
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Acessibilidade do Androide PY", style = MaterialTheme.typography.titleMedium)
            Text(statusTitle, style = MaterialTheme.typography.labelLarge)
            Text(statusDescription, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Nesta versão, o serviço recebe somente sinais de mudança de janela. Ele não lê textos, não captura imagens e não executa toques ou gestos.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Serviços de acessibilidade podem observar mudanças na interface. Habilite somente se compreender essa finalidade. A ativação é opcional e manual; você pode desabilitar o serviço nas configurações do Android a qualquer momento.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Abrir configurações de acessibilidade")
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    scripts: List<ScriptEntity>,
    accessibilityStatus: AccessibilityStatus,
    onOpenAccessibilitySettings: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    feedback: String,
    errorMessage: String,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onOpen: (String) -> Unit,
    onDuplicate: (ScriptEntity) -> Unit,
    onExport: (ScriptEntity) -> Unit,
    onDelete: (ScriptEntity) -> Unit
) {
    val filtered = scripts.filter {
        searchQuery.isBlank() ||
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true) ||
            it.tagsJson.contains(searchQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 54.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Androide PY", style = MaterialTheme.typography.headlineLarge)
        Text("Biblioteca de scripts", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onCreate, modifier = Modifier.weight(1f)) { Text("Novo script") }
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Importar .py") }
        }
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Pesquisar por nome, descrição ou tag") },
            singleLine = true
        )
        if (feedback.isNotBlank()) Text(feedback, color = MaterialTheme.colorScheme.primary)
        if (errorMessage.isNotBlank()) Text(errorMessage, color = MaterialTheme.colorScheme.error)
        if (filtered.isEmpty()) {
            Text(
                if (scripts.isEmpty()) "Sua biblioteca está vazia. Crie ou importe um script."
                else "Nenhum script corresponde à pesquisa.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { script ->
                    var menuExpanded by remember(script.id) { mutableStateOf(false) }
                    Card(modifier = Modifier.fillMaxWidth(), shape = AndroidePyGeometry.Panel,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).clickable { onOpen(script.id) },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(script.name, style = MaterialTheme.typography.titleMedium)
                                if (script.description.isNotBlank()) {
                                    Text(script.description, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                                Text(
                                    "Atualizado em ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(script.updatedAtEpochMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box {
                                TextButton(onClick = { menuExpanded = true }) { Text("⋮") }
                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                    DropdownMenuItem(text = { Text("Abrir") }, onClick = { menuExpanded = false; onOpen(script.id) })
                                    DropdownMenuItem(text = { Text("Duplicar") }, onClick = { menuExpanded = false; onDuplicate(script) })
                                    DropdownMenuItem(text = { Text("Exportar") }, onClick = { menuExpanded = false; onExport(script) })
                                    DropdownMenuItem(text = { Text("Excluir") }, onClick = { menuExpanded = false; onDelete(script) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScriptEditorScreen(
    script: ScriptEntity,
    repository: com.samuel.androidepy.data.ScriptRepository,
    executionRepository: com.samuel.androidepy.data.ScriptExecutionRepository,
    executor: com.samuel.androidepy.execution.ScriptExecutor,
    onBack: () -> Unit,
    onExport: (ScriptEntity) -> Unit,
    feedback: String,
    errorMessage: String,
    onFeedback: (String) -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var baseline by remember(script.id) { mutableStateOf(script) }
    var name by remember(script.id) { mutableStateOf(script.name) }
    var description by remember(script.id) { mutableStateOf(script.description) }
    var tagsText by remember(script.id) { mutableStateOf(parseStringArray(script.tagsJson).joinToString(", ")) }
    var parametersJson by remember(script.id) { mutableStateOf(script.parametersJson) }
    var dependenciesText by remember(script.id) { mutableStateOf(parseStringArray(script.dependenciesJson).joinToString("\n")) }
    var sourceCode by remember(script.id) { mutableStateOf(script.sourceCode) }
    var parameterInputs by remember(script.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var executionStatus by remember { mutableStateOf("Pronto") }
    var activeExecutionId by remember { mutableStateOf<String?>(null) }
    var consoleStdout by remember { mutableStateOf("") }
    var consoleStderr by remember { mutableStateOf("") }
    var consoleError by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showParameters by remember { mutableStateOf(false) }
    var showMetadata by remember { mutableStateOf(false) }
    var showVersions by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(false) }
    var showExitConfirmation by remember { mutableStateOf(false) }
    var showRunConfirmation by remember { mutableStateOf(false) }

    val history by executionRepository.observeForScript(script.id).collectAsState(initial = emptyList())
    val versions by repository.observeVersions(script.id).collectAsState(initial = emptyList())
    val dirty = name != baseline.name ||
        description != baseline.description ||
        tagsText != parseStringArray(baseline.tagsJson).joinToString(", ") ||
        parametersJson != baseline.parametersJson ||
        dependenciesText != parseStringArray(baseline.dependenciesJson).joinToString("\n") ||
        sourceCode != baseline.sourceCode

    LaunchedEffect(script) {
        baseline = script
        name = script.name
        description = script.description
        tagsText = parseStringArray(script.tagsJson).joinToString(", ")
        parametersJson = script.parametersJson
        dependenciesText = parseStringArray(script.dependenciesJson).joinToString("\n")
        sourceCode = script.sourceCode
    }

    LaunchedEffect(executor, script.id) {
        executor.updates.collect { update ->
            if (update.executionId != activeExecutionId) return@collect
            executionStatus = update.status.name
            update.result?.let { result ->
                consoleStdout = result.stdout
                consoleStderr = result.stderr
                consoleError = result.error?.let { "${it.type}: ${it.message}\n${it.traceback}" }.orEmpty()
            }
        }
    }

    fun tagsAsJson(): String = JSONArray(
        tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    ).toString()

    fun dependenciesAsJson(): String = JSONArray(
        dependenciesText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    ).toString()

    suspend fun saveCurrent(): ScriptEntity {
        val saved = withContext(Dispatchers.IO) {
            repository.save(
                scriptId = script.id,
                name = name,
                sourceCode = sourceCode,
                description = description,
                tagsJson = tagsAsJson(),
                parametersJson = parametersJson,
                dependenciesJson = dependenciesAsJson()
            )
        }
        baseline = saved
        onFeedback("Alterações salvas. Versão ${repository.getVersions(saved.id).firstOrNull()?.versionNumber ?: "—"}.")
        return saved
    }

    suspend fun executeSaved(saved: ScriptEntity) {
        val resolvedParameters = ScriptParameterResolver.resolve(saved.parametersJson, buildParameterValues(saved.parametersJson, parameterInputs))
        val latestVersion = withContext(Dispatchers.IO) {
            repository.getVersions(saved.id).firstOrNull()?.versionNumber
        }
        val request = ScriptExecutionRequest(
            sourceCode = saved.sourceCode,
            scriptId = saved.id,
            parametersJson = resolvedParameters
        )
        withContext(Dispatchers.IO) {
            executionRepository.recordQueued(
                saved, request.executionId, latestVersion,
                resolvedParameters, request.queuedAtEpochMs
            )
        }
        activeExecutionId = request.executionId
        executionStatus = "QUEUED"
        consoleStdout = ""
        consoleStderr = ""
        consoleError = ""
        showConsole = true
        executor.submit(request)
        onFeedback("Execução enviada para a fila.")
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 54.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = {
                if (dirty) showExitConfirmation = true else onBack()
            }) { Text("‹") }
            Column(modifier = Modifier.weight(1f)) {
                Text(name.ifBlank { "Script sem título" }, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(if (dirty) "Alterações não salvas" else "Todas as alterações salvas",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(
                enabled = !busy,
                onClick = {
                    scope.launch {
                        busy = true
                        try { saveCurrent() }
                        catch (error: Exception) { onError(error.message ?: "Falha ao salvar.") }
                        finally { busy = false }
                    }
                }
            ) { Text("Salvar") }
            TextButton(
                enabled = !busy,
                onClick = {
                    if (dirty) showRunConfirmation = true
                    else scope.launch {
                        busy = true
                        try { executeSaved(baseline) }
                        catch (error: Exception) { onError(error.message ?: "Não foi possível executar.") }
                        finally { busy = false }
                    }
                }
            ) { Text("Executar", color = MaterialTheme.colorScheme.primary) }
            Box {
                TextButton(onClick = { showMoreMenu = true }) { Text("⋮") }
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                    DropdownMenuItem(text = { Text("Parâmetros") }, onClick = { showMoreMenu = false; showParameters = true })
                    DropdownMenuItem(text = { Text("Configurações do script") }, onClick = { showMoreMenu = false; showMetadata = true })
                    DropdownMenuItem(text = { Text("Histórico de versões") }, onClick = { showMoreMenu = false; showVersions = true })
                    DropdownMenuItem(text = { Text("Histórico de execuções") }, onClick = { showMoreMenu = false; showHistory = true })
                    DropdownMenuItem(text = { Text("Exportar .py") }, onClick = {
                        showMoreMenu = false
                        onExport(script.copy(name = name, sourceCode = sourceCode))
                    })
                }
            }
        }

        SoraPythonEditor(
            sourceCode = sourceCode,
            onSourceCodeChange = { sourceCode = it },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { showParameters = true }) { Text("Parâmetros  ›") }
            TextButton(onClick = { showConsole = true }) {
                Text("Console  ·  $executionStatus")
            }
        }
        if (feedback.isNotBlank()) Text(feedback, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        if (errorMessage.isNotBlank()) Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = { Text("Alterações não salvas") },
            text = { Text("Deseja salvar as alterações antes de sair do editor?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        busy = true
                        try {
                            saveCurrent()
                            showExitConfirmation = false
                            onBack()
                        } catch (error: Exception) {
                            onError(error.message ?: "Não foi possível salvar.")
                        } finally { busy = false }
                    }
                }) { Text("Salvar e sair") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showExitConfirmation = false; onBack() }) { Text("Descartar") }
                    TextButton(onClick = { showExitConfirmation = false }) { Text("Cancelar") }
                }
            }
        )
    }

    if (showRunConfirmation) {
        AlertDialog(
            onDismissRequest = { showRunConfirmation = false },
            title = { Text("Salvar e executar?") },
            text = { Text("O script será salvo como uma nova versão antes de iniciar a execução. O rascunho não será executado sem persistência.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        busy = true
                        try {
                            val saved = saveCurrent()
                            showRunConfirmation = false
                            executeSaved(saved)
                        } catch (error: Exception) {
                            onError(error.message ?: "Não foi possível salvar e executar.")
                        } finally { busy = false }
                    }
                }) { Text("Salvar e executar") }
            },
            dismissButton = { TextButton(onClick = { showRunConfirmation = false }) { Text("Cancelar") } }
        )
    }

    if (showMetadata) {
        AlertDialog(
            onDismissRequest = { showMetadata = false },
            title = { Text("Configurações do script") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição") }, minLines = 2)
                    OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags separadas por vírgula") })
                    OutlinedTextField(
                        value = parametersJson, onValueChange = { parametersJson = it },
                        label = { Text("Definições de parâmetros (JSON)") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        minLines = 3
                    )
                    OutlinedTextField(
                        value = dependenciesText, onValueChange = { dependenciesText = it },
                        label = { Text("Dependências — uma por linha") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        minLines = 2
                    )
                    Text(
                        "Dependências adicionais precisam ser compatíveis com Chaquopy/Python 3.13 e incluídas no build. Não há instalação PyPI automática no aparelho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showMetadata = false }) { Text("Concluir") } },
            dismissButton = { TextButton(onClick = { showMetadata = false }) { Text("Fechar") } }
        )
    }

    if (showParameters) {
        Dialog(onDismissRequest = { showParameters = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(18.dp).heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Parâmetros da execução", style = MaterialTheme.typography.titleLarge)
                    val definitions = remember(parametersJson) {
                        runCatching {
                            val array = JSONArray(parametersJson)
                            (0 until array.length()).mapNotNull { array.optJSONObject(it) }
                        }.getOrDefault(emptyList())
                    }
                    if (definitions.isEmpty()) {
                        Text("Este script não declara parâmetros.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        definitions.forEach { definition ->
                            val parameterName = definition.optString("name", "")
                            val type = definition.optString("type", "string").lowercase()
                            val defaultValue = definition.opt("default")?.toString().orEmpty()
                            val currentValue = parameterInputs[parameterName] ?: defaultValue
                            Text(parameterName, style = MaterialTheme.typography.labelLarge)
                            if (type == "boolean") {
                                val checked = (parameterInputs[parameterName] ?: defaultValue).toBooleanStrictOrNull() ?: false
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(checked = checked, onCheckedChange = {
                                        parameterInputs = parameterInputs + (parameterName to it.toString())
                                    })
                                    Text(if (checked) "Verdadeiro" else "Falso")
                                }
                            } else {
                                OutlinedTextField(
                                    value = parameterInputs[parameterName] ?: defaultValue,
                                    onValueChange = { parameterInputs = parameterInputs + (parameterName to it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(if (definition.optBoolean("required", false)) "$type · obrigatório" else type) },
                                    singleLine = type != "json"
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showParameters = false }) { Text("Fechar") }
                    }
                }
            }
        }
    }

    if (showVersions) {
        AlertDialog(
            onDismissRequest = { showVersions = false },
            title = { Text("Histórico de versões") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (versions.isEmpty()) Text("Ainda não há versões salvas.")
                    versions.forEach { version ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("Versão ${version.versionNumber}", style = MaterialTheme.typography.titleSmall)
                                Text("Salva em ${version.createdAtEpochMs}", style = MaterialTheme.typography.bodySmall)
                                Text(version.sourceCode.lineSequence().take(2).joinToString(" ").take(120),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(enabled = !dirty, onClick = {
                                    scope.launch {
                                        try {
                                            val restored = withContext(Dispatchers.IO) {
                                                repository.restoreVersion(script.id, version.versionNumber)
                                            }
                                            baseline = restored
                                            name = restored.name
                                            description = restored.description
                                            tagsText = parseStringArray(restored.tagsJson).joinToString(", ")
                                            parametersJson = restored.parametersJson
                                            dependenciesText = parseStringArray(restored.dependenciesJson).joinToString("\n")
                                            sourceCode = restored.sourceCode
                                            showVersions = false
                                            onFeedback("Versão ${version.versionNumber} restaurada como nova versão.")
                                        } catch (error: Exception) {
                                            onError(error.message ?: "Não foi possível restaurar a versão.")
                                        }
                                    }
                                }) { Text("Restaurar") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVersions = false }) { Text("Fechar") } }
        )
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Histórico de execuções") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (history.isEmpty()) Text("Ainda não há execuções registradas.")
                    history.forEach { execution ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${execution.status} · versão ${execution.scriptVersionNumber ?: "—"}",
                                    style = MaterialTheme.typography.titleSmall)
                                Text("Início: ${execution.startedAtEpochMs ?: execution.queuedAtEpochMs}",
                                    style = MaterialTheme.typography.bodySmall)
                                if (execution.stdout.isNotBlank()) Text(execution.stdout.take(500),
                                    fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                if (execution.stderr.isNotBlank()) Text(execution.stderr.take(500),
                                    color = MaterialTheme.colorScheme.error, fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Fechar") } }
        )
    }

    if (showConsole) {
        ModalBottomSheet(
            onDismissRequest = { showConsole = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Console · $executionStatus", style = MaterialTheme.typography.titleMedium)
                Text("stdout", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(consoleStdout.ifBlank { "(sem saída)" }, fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall)
                Text("stderr", style = MaterialTheme.typography.labelLarge)
                Text(consoleStderr.ifBlank { "(vazio)" }, fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall)
                if (consoleError.isNotBlank()) {
                    Text("Exceção", color = MaterialTheme.colorScheme.error)
                    Text(consoleError, color = MaterialTheme.colorScheme.error,
                        fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun buildParameterValues(definitionsJson: String, inputs: Map<String, String>): String {
    val definitions = JSONArray(definitionsJson)
    val values = org.json.JSONObject()
    for (index in 0 until definitions.length()) {
        val definition = definitions.optJSONObject(index) ?: continue
        val name = definition.optString("name", "")
        if (!inputs.containsKey(name)) continue
        val raw = inputs[name].orEmpty()
        val type = definition.optString("type", "string").lowercase()
        val value: Any = when (type) {
            "integer" -> raw.toLongOrNull() ?: throw IllegalArgumentException("O parâmetro '$name' precisa ser um inteiro.")
            "number" -> raw.toDoubleOrNull() ?: throw IllegalArgumentException("O parâmetro '$name' precisa ser numérico.")
            "boolean" -> raw.toBooleanStrictOrNull() ?: throw IllegalArgumentException("O parâmetro '$name' precisa ser verdadeiro ou falso.")
            "json" -> org.json.JSONTokener(raw).nextValue()
            else -> raw
        }
        values.put(name, value)
    }
    return values.toString()
}

private fun parseStringArray(json: String): List<String> = try {
    val array = JSONArray(json)
    (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
} catch (_: Exception) {
    emptyList()
}

private fun safePythonFilename(name: String): String {
    val safe = name.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_', '.')
    val base = safe.removeSuffix(".py").ifBlank { "script" }
    return "$base.py".take(100)
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return context.contentResolver.query(
        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}

private fun readUtf8Script(context: android.content.Context, uri: Uri): String {
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= MAX_SCRIPT_BYTES) { "O arquivo excede o limite de 1 MiB." }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: error("Não foi possível abrir o arquivo selecionado.")

    val decoder = StandardCharsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
    return decoder.decode(ByteBuffer.wrap(bytes)).toString()
}
