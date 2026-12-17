package com.eugene.lift.ui.feature.settings

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.R
import com.eugene.lift.domain.error.AppError
import com.eugene.lift.domain.error.AppResult
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun SettingsRoute(
    onNavigateBack: () -> Unit = {},
    onReplayTour: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val contactEmail = stringResource(R.string.setting_contact_email)
    val contactSubject = stringResource(R.string.setting_email_subject)
    val contactChooserTitle = stringResource(R.string.setting_email_chooser_title)
    val exportSuccess = stringResource(R.string.settings_export_success)
    val exportFailure = stringResource(R.string.settings_export_failure)
    val importSuccess = stringResource(R.string.settings_import_success)
    val importFailure = stringResource(R.string.settings_import_failure)
    val importInvalid = stringResource(R.string.settings_import_invalid)
    val importConfirmTitle = stringResource(R.string.settings_import_confirm_title)
    val importConfirmMessage = stringResource(R.string.settings_import_confirm_message)
    val importConfirm = stringResource(R.string.settings_import_confirm)
    val importCancel = stringResource(R.string.settings_import_cancel)
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var activeSubmenu by rememberSaveable { mutableStateOf<SettingsSubmenu?>(null) }

    BackHandler(enabled = activeSubmenu != null) {
        activeSubmenu = null
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    ?: error("Unable to open export destination")
            }.onSuccess {
                Toast.makeText(context, exportSuccess, Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, exportFailure, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to open import source")
            }.onSuccess { json ->
                pendingImportJson = json
            }.onFailure {
                Toast.makeText(context, importFailure, Toast.LENGTH_SHORT).show()
            }
        }
    }

    pendingImportJson?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text(importConfirmTitle) },
            text = { Text(importConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportJson = null
                        scope.launch {
                            when (val result = viewModel.importBackupJson(json)) {
                                is AppResult.Success -> {
                                    Toast.makeText(context, importSuccess, Toast.LENGTH_SHORT).show()
                                    (context as? Activity)?.recreate()
                                }
                                is AppResult.Error -> {
                                    val errorMessage = when (result.error) {
                                        AppError.Validation -> importInvalid
                                        else -> importFailure
                                    }
                                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                ) { Text(importConfirm) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) {
                    Text(importCancel)
                }
            }
        )
    }

    SettingsScreen(
        uiState = uiState,
        activeSubmenu = activeSubmenu,
        onSubmenuSelected = { activeSubmenu = it },
        onReplayTour = onReplayTour,
        onNavigateBack = {
            if (activeSubmenu != null) {
                activeSubmenu = null
            } else {
                onNavigateBack()
            }
        },
        onEvent = { event ->
            when (event) {
                SettingsUiEvent.ContactUsClicked -> {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = "mailto:$contactEmail".toUri()
                        putExtra(Intent.EXTRA_SUBJECT, contactSubject)
                    }
                    context.startActivity(Intent.createChooser(intent, contactChooserTitle))
                }
                SettingsUiEvent.ExportDataClicked -> {
                    val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                    exportLauncher.launch("lift-backup-$timestamp.json")
                }
                SettingsUiEvent.ImportDataClicked -> {
                    importLauncher.launch(arrayOf("application/json", "text/plain"))
                }
                else -> viewModel.onEvent(event)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    activeSubmenu: SettingsSubmenu? = null,
    onSubmenuSelected: (SettingsSubmenu) -> Unit = {},
    onReplayTour: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onEvent: (SettingsUiEvent) -> Unit
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val packageInfo = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    val versionName = packageInfo.versionName.orEmpty()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(activeSubmenu?.titleRes ?: R.string.title_settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        AnimatedContent(
            targetState = activeSubmenu,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            label = "settings_submenu"
        ) { submenu ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                when (submenu) {
                    null -> SettingsHubList(
                        uiState = uiState,
                        versionName = versionName,
                        onSubmenuSelected = onSubmenuSelected
                    )
                    SettingsSubmenu.APPEARANCE -> AppearanceSettingsContent(
                        uiState = uiState,
                        onEvent = onEvent
                    )
                    SettingsSubmenu.UNITS -> UnitsSettingsContent(
                        uiState = uiState,
                        onEvent = onEvent
                    )
                    SettingsSubmenu.WORKOUT -> WorkoutSettingsContent(
                        uiState = uiState,
                        onEvent = onEvent
                    )
                    SettingsSubmenu.DATA -> DataSettingsContent(onEvent = onEvent)
                    SettingsSubmenu.HELP -> HelpSettingsContent(onReplayTour = onReplayTour)
                    SettingsSubmenu.ABOUT -> AboutSettingsContent(
                        versionName = versionName,
                        onEvent = onEvent
                    )
                }
            }
        }
    }
}
