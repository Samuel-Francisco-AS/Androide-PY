package com.samuel.androidepy.ui

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import com.samuel.androidepy.AndroidePyApplication
import com.samuel.androidepy.accessibility.AccessibilityStatus
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun MainScreen(application: AndroidePyApplication) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var settingsVisible by rememberSaveable { mutableStateOf(false) }
    var editorRequestKey by rememberSaveable { mutableIntStateOf(0) }
    val accessibilityStatus by application.accessibilityGateway.status.collectAsState()
    val viewConfiguration = LocalViewConfiguration.current
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { application.accessibilityGateway.refreshStatus() }

    BackHandler(drawerState.isOpen || settingsVisible) {
        if (drawerState.isOpen) scope.launch { drawerState.close() }
        else settingsVisible = false
    }

    ModalNavigationDrawer(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(
            WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)
        ),
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 300.dp).fillMaxSize(),
                windowInsets = WindowInsets(0, 0, 0, 0),
                drawerShape = AndroidePyGeometry.Drawer,
                drawerContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                drawerContentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ANDROIDE / PY", style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary)
                    Text("AMBIENTE DE AUTOMAÇÃO", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    NavigationDrawerItem(
                        label = { Text("Principal / Biblioteca") },
                        selected = !settingsVisible,
                        onClick = {
                            settingsVisible = false
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("Editor Python") },
                        selected = false,
                        onClick = {
                            settingsVisible = false
                            editorRequestKey++
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("Configurações") },
                        selected = settingsVisible,
                        onClick = {
                            settingsVisible = true
                            scope.launch { drawerState.close() }
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text(
                        when (accessibilityStatus) {
                            AccessibilityStatus.CONNECTED -> "● Serviço conectado"
                            AccessibilityStatus.DISCONNECTED -> "● Serviço desconectado"
                            AccessibilityStatus.NOT_ENABLED -> "● Acessibilidade não habilitada"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (accessibilityStatus == AccessibilityStatus.CONNECTED)
                            MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize().edgeDrawerGesture(
                    touchSlop = viewConfiguration.touchSlop,
                    onOpen = { scope.launch { drawerState.open() } }
                )
            ) {
                WorkspaceScreen(application = application, editorRequestKey = editorRequestKey)
                if (settingsVisible) {
                    SettingsDestination(
                        application = application,
                        status = accessibilityStatus,
                        onBack = { settingsVisible = false },
                        onOpenAccessibility = {
                            settingsLauncher.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }
                    )
                }
            }
            TextButton(
                onClick = { scope.launch { drawerState.open() } },
                modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 8.dp)
            ) { Text("☰ Menu", color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun SettingsDestination(
    application: AndroidePyApplication,
    status: AccessibilityStatus,
    onBack: () -> Unit,
    onOpenAccessibility: () -> Unit
) {
    val statusTitle = when (status) {
        AccessibilityStatus.NOT_ENABLED -> "Não habilitado"
        AccessibilityStatus.DISCONNECTED -> "Habilitado, mas desconectado"
        AccessibilityStatus.CONNECTED -> "Conectado"
    }
    val statusDescription = when (status) {
        AccessibilityStatus.NOT_ENABLED -> "O serviço ainda não foi autorizado nas configurações do Android."
        AccessibilityStatus.DISCONNECTED -> "A autorização está ativa, mas o Android ainda não conectou o serviço."
        AccessibilityStatus.CONNECTED -> "O Android conectou o serviço de acessibilidade."
    }
    val diagnostics = remember(application) {
        runCatching { JSONObject(application.diagnostics.statusJson()).toString(2) }
            .getOrElse { "Diagnóstico indisponível: ${it.message}" }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 54.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("‹ Voltar") }
                Spacer(Modifier.weight(1f))
                Text("CONFIGURAÇÕES", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Estado do aplicativo", style = MaterialTheme.typography.headlineMedium)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Acessibilidade", style = MaterialTheme.typography.titleMedium)
                        Text(statusTitle, color = if (status == AccessibilityStatus.CONNECTED)
                            MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                        Text(statusDescription, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "O serviço recebe somente sinais de mudança de janela nesta versão. Não lê textos, não captura imagens e não executa toques ou gestos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onOpenAccessibility) {
                            Text("Abrir configurações de acessibilidade do Android")
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Diagnóstico", style = MaterialTheme.typography.titleMedium)
                        Text("Monitoramento técnico do processo e do armazenamento de logs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(diagnostics, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Sobre", style = MaterialTheme.typography.titleMedium)
                        Text("Androide PY · 0.1.0")
                        Text("Ambiente local de desenvolvimento e automação Python para Android.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun Modifier.edgeDrawerGesture(
    touchSlop: Float,
    onOpen: () -> Unit
): Modifier = pointerInput(touchSlop, onOpen) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
        if (down.position.x > 24.dp.toPx()) return@awaitEachGesture
        val origin = down.position
        var decided = false
        var finished = false
        while (!finished) {
            val event = awaitPointerEvent(PointerEventPass.Final)
            if (event.changes.size != 1) {
                finished = true
                continue
            }
            val change = event.changes.first()
            if (!change.pressed) {
                finished = true
                continue
            }
            if (change.isConsumed) {
                finished = true
                continue
            }
            val dx = change.position.x - origin.x
            val dy = change.position.y - origin.y
            if (!decided && (kotlin.math.abs(dx) > touchSlop || kotlin.math.abs(dy) > touchSlop)) {
                decided = true
                if (dx > 0f && dx >= 3f * kotlin.math.abs(dy)) {
                    change.consume()
                    onOpen()
                } else {
                    finished = true
                }
            } else if (decided) {
                change.consume()
            }
        }
    }
}
