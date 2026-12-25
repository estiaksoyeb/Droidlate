package com.droidlate.app.ui.dashboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidlate.app.core.model.ExportResult
import com.droidlate.app.core.model.LanguageInfo
import com.droidlate.app.core.model.ProjectInfo
import com.droidlate.app.ui.components.EmptyOrLoadingState
import com.droidlate.app.ui.components.LargeTopBar
import com.droidlate.app.ui.components.MetaChip
import com.droidlate.app.ui.components.MonogramTile
import com.droidlate.app.ui.components.SearchField
import com.droidlate.app.ui.components.SelectableChip
import com.droidlate.app.ui.components.SlimProgressBar
import com.droidlate.app.ui.components.StatusPill
import com.droidlate.app.ui.components.TonalCard
import com.droidlate.app.ui.components.safeBottomInset
import com.droidlate.app.ui.theme.DroidlateShapes
import com.droidlate.app.ui.theme.LocalStatusColors
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun DashboardScreen(
    projectId: String,
    viewModel: DashboardViewModel,
    onNavigateBack: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    val project by viewModel.project.collectAsState()
    val languages by viewModel.languages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isExporting by viewModel.isExporting.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val syncSuccessMessage by viewModel.syncSuccessMessage.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val pinnedLanguages by viewModel.pinnedLanguages.collectAsState()
    val status = LocalStatusColors.current

    var showAddLanguageDialog by remember { mutableStateOf(false) }
    var showSyncConfirmDialog by remember { mutableStateOf(false) }
    var showLinkAndSyncDialog by remember { mutableStateOf(false) }
    var showExportOptionsDialog by remember { mutableStateOf(false) }
    var showDashboardHelpDialog by remember { mutableStateOf(false) }
    var pendingExportResult by remember { mutableStateOf<ExportResult?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null && pendingExportResult != null) {
            val saved = viewModel.saveZipToUri(pendingExportResult!!.zipFile, uri)
            scope.launch {
                if (saved) {
                    snackbarHostState.showSnackbar("Export ZIP saved to storage successfully!", duration = SnackbarDuration.Short)
                } else {
                    snackbarHostState.showSnackbar("Failed to save ZIP to storage.", duration = SnackbarDuration.Long)
                }
            }
        }
    }

    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            scope.launch {
                snackbarHostState.showSnackbar(errorMessage ?: "An error occurred", duration = SnackbarDuration.Long)
                viewModel.clearError()
            }
        }
    }

    LaunchedEffect(syncSuccessMessage) {
        if (syncSuccessMessage != null) {
            scope.launch {
                snackbarHostState.showSnackbar(syncSuccessMessage ?: "Synced successfully!", duration = SnackbarDuration.Short)
                viewModel.clearSyncSuccessMessage()
            }
        }
    }

    val filteredLanguages = remember(languages, searchQuery, pinnedLanguages) {
        val base = if (searchQuery.isBlank()) languages
        else languages.filter {
            it.folder.contains(searchQuery, ignoreCase = true) ||
            it.locale.contains(searchQuery, ignoreCase = true)
        }
        base.sortedWith(
            compareByDescending<LanguageInfo> { pinnedLanguages.contains(it.folder) }
                .thenBy { it.folder }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopBar(
                title = project?.name ?: "Project Dashboard",
                subtitle = project?.let { proj ->
                    try {
                        val rel = proj.activeResDir.relativeTo(proj.rootDir).path.replace("\\", "/")
                        val parts = rel.split("/")
                        if (parts.size > 2 && parts[0].contains("-")) parts.drop(1).joinToString("/") else rel
                    } catch (_: Exception) {
                        proj.activeResDir.name
                    }
                } ?: "Resource Workspace",
                onBack = onNavigateBack,
                actions = {
                    FilledIconButton(
                        onClick = {
                            if (project?.isLocal == true) showLinkAndSyncDialog = true
                            else showSyncConfirmDialog = true
                        },
                        enabled = !isSyncing && !isLoading,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.size(42.dp),
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = "Sync from GitHub", modifier = Modifier.size(21.dp))
                        }
                    }
                    IconButton(onClick = { viewModel.fetchLanguages() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(
                        onClick = {
                            viewModel.exportZip { result ->
                                pendingExportResult = result
                                showExportOptionsDialog = true
                            }
                        },
                        enabled = !isExporting && languages.isNotEmpty(),
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.FileDownload, contentDescription = "Export Translations", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    IconButton(onClick = { showDashboardHelpDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Dashboard Guide",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddLanguageDialog = true },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Language", modifier = Modifier.size(28.dp))
            }
        },
    ) { paddingValues ->
        if (isLoading && languages.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .safeBottomInset(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Multi-module selector chips
                if ((project?.availableResDirPaths?.size ?: 0) > 1) {
                    item {
                        Column(modifier = Modifier.padding(top = 2.dp)) {
                            Text(
                                text = "Resource Module",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                items(project!!.availableResDirPaths) { resPath ->
                                    val isSelected = resPath == project!!.activeResDirPath
                                    val chipLabel = try {
                                        val rel = File(resPath).relativeTo(project!!.rootDir).path.replace("\\", "/")
                                        val parts = rel.split("/")
                                        if (parts.size > 2 && parts[0].contains("-")) parts.drop(1).joinToString("/") else rel
                                    } catch (_: Exception) {
                                        File(resPath).parentFile?.name?.let { "$it/res" } ?: "res"
                                    }
                                    SelectableChip(
                                        selected = isSelected,
                                        onClick = { viewModel.switchResModule(resPath) },
                                        label = chipLabel,
                                    )
                                }
                            }
                        }
                    }
                }

                // Summary card
                item {
                    val totalKeys = languages.firstOrNull()?.total ?: 0
                    val avgProgress = if (languages.isNotEmpty()) languages.map { it.progress }.average().toInt() else 0
                    val totalOutdated = languages.sumOf { it.outdated }

                    TonalCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Localization Progress",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$totalKeys source keys across ${languages.size} locales",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "$avgProgress%",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            SlimProgressBar(
                                progress = avgProgress / 100f,
                                height = 8,
                            )

                            if (totalOutdated > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                StatusPill(
                                    text = "$totalOutdated outdated strings need re-translation",
                                    color = status.yellow,
                                    backgroundColor = status.yellowBg,
                                )
                            }
                        }
                    }
                }

                // Search field
                item {
                    SearchField(
                        value = searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        placeholder = "Filter languages (e.g. 'es', 'fr')...",
                        leadingIcon = Icons.Default.Search,
                    )
                }

                // Language list header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Languages",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        MetaChip(text = "${filteredLanguages.size} shown")
                    }
                }

                if (filteredLanguages.isEmpty()) {
                    item {
                        EmptyOrLoadingState(
                            icon = Icons.Default.Search,
                            title = if (searchQuery.isNotEmpty()) "No matching languages" else "No target languages found",
                            message = "Tap the + button below to add your first language.",
                            pulsing = false,
                        )
                    }
                } else {
                    items(filteredLanguages, key = { it.folder }) { lang ->
                        LanguageCardItem(
                            language = lang,
                            isPinned = pinnedLanguages.contains(lang.folder),
                            onTogglePin = { viewModel.togglePinLanguage(lang.folder) },
                            onClick = { onLanguageSelected(lang.folder) },
                        )
                    }
                }
            }
        }
    }

    if (showAddLanguageDialog) {
        AddLanguageDialog(
            onDismiss = { showAddLanguageDialog = false },
            onConfirm = { localeCode ->
                viewModel.addLanguage(localeCode) {
                    showAddLanguageDialog = false
                }
            },
        )
    }

    if (showSyncConfirmDialog && project != null) {
        SyncConfirmDialog(
            project = project!!,
            onDismiss = { showSyncConfirmDialog = false },
            onConfirm = {
                showSyncConfirmDialog = false
                viewModel.syncWithGitHub()
            },
            onChangeRepo = {
                showSyncConfirmDialog = false
                showLinkAndSyncDialog = true
            },
        )
    }

    if (showLinkAndSyncDialog && project != null) {
        LinkAndSyncDialog(
            initialUrl = project!!.remoteCoordinatesFormatted,
            isLocalProject = project!!.isLocal,
            onDismiss = { showLinkAndSyncDialog = false },
            onConfirm = { urlInput ->
                showLinkAndSyncDialog = false
                viewModel.linkAndSyncWithGitHub(urlInput)
            },
        )
    }

    if (showExportOptionsDialog && pendingExportResult != null) {
        ExportOptionsDialog(
            exportResult = pendingExportResult!!,
            onDismiss = {
                showExportOptionsDialog = false
            },
            onShare = {
                showExportOptionsDialog = false
                viewModel.triggerShareIntent(pendingExportResult!!)
            },
            onSaveToStorage = {
                showExportOptionsDialog = false
                createDocumentLauncher.launch(pendingExportResult!!.zipFile.name)
            },
        )
    }

    if (showDashboardHelpDialog) {
        DashboardHelpDialog(onDismiss = { showDashboardHelpDialog = false })
    }
}

@Composable
fun ExportOptionsDialog(
    exportResult: ExportResult,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onSaveToStorage: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Translations", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Packaged translation resources and metadata ledger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = DroidlateShapes.Inner,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = exportResult.zipFile.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Includes ${exportResult.fileCount} files (strings.xml + .translation_metadata)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val sizeKb = (exportResult.totalSizeBytes / 1024.0).let { "%.1f KB".format(it) }
                        Text(
                            text = "Archive size: $sizeKb",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onSaveToStorage,
                    modifier = Modifier.fillMaxWidth(),
                    shape = DroidlateShapes.Pill,
                ) {
                    Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save to Device Storage", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth(),
                    shape = DroidlateShapes.Pill,
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share via App", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
fun SyncConfirmDialog(
    project: ProjectInfo,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onChangeRepo: () -> Unit
) {
    val repoLabel = if (!project.branch.isNullOrBlank()) "${project.owner}/${project.repo}@${project.branch}" else "${project.owner}/${project.repo}"
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = { Text("Sync with Upstream GitHub", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Pull latest commits from '$repoLabel'?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Base English string files will be updated to detect new, modified, and deleted keys.\n• All existing target translations in 'values-*/' and metadata are 100% preserved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = onChangeRepo,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Change Repository / Branch", style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, shape = DroidlateShapes.Pill) {
                Text("Sync Now", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun LinkAndSyncDialog(
    initialUrl: String = "",
    isLocalProject: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf(initialUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = {
            Text(
                text = if (isLocalProject) "Link Upstream Repository" else "Change Upstream Repository",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                Text(
                    text = if (isLocalProject) {
                        "This project was imported from a local ZIP file without a repository URL. Enter a GitHub repository to sync base English strings."
                    } else {
                        "Enter the GitHub repository URL or shorthand to sync this project with."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it.trim() },
                    placeholder = { Text("e.g. estiaksoyeb/TypeAssist") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = DroidlateShapes.Inner,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                if (clipboard?.hasPrimaryClip() == true && clipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true) {
                                    val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                                    urlInput = text.trim()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste from clipboard",
                            )
                        }
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Formats: 'owner/repo', 'owner/repo@branch', or full GitHub URL.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (urlInput.isNotBlank()) onConfirm(urlInput) },
                enabled = urlInput.isNotBlank(),
                shape = DroidlateShapes.Pill,
            ) {
                Text(if (isLocalProject) "Link & Sync" else "Update & Sync", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * The MPVRex-style folder card, applied to a target language: a rounded
 * monogram tile on the left, the folder name and metadata chips on the right,
 * and the progress pill + bar underneath.
 */
@Composable
fun LanguageCardItem(
    language: LanguageInfo,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val status = LocalStatusColors.current
    val complete = language.progress == 100

    val container = if (isPinned) scheme.primaryContainer.copy(alpha = 0.35f) else scheme.surfaceContainerLow
    val tileColor = if (complete) status.green else scheme.primary
    val tileContainer = if (complete) status.greenBg else scheme.primaryContainer

    TonalCard(
        modifier = Modifier.clickable(onClick = onClick),
        containerColor = container,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonogramTile(
                    text = language.locale.take(2).uppercase().ifBlank { language.folder.take(2).uppercase() },
                    tint = if (complete) tileColor else scheme.onPrimaryContainer,
                    container = tileContainer,
                    size = 52,
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = language.folder,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isPinned) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = scheme.primary.copy(alpha = 0.18f),
                                shape = DroidlateShapes.Pill,
                            ) {
                                Text(
                                    text = "PINNED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MetaChip(text = "${language.translated} of ${language.total}")
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${language.progress}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (complete) status.green else scheme.primary,
                    )
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (isPinned) "Unpin language" else "Pin language",
                            tint = if (isPinned) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SlimProgressBar(
                progress = language.progress / 100f,
                color = if (complete) status.green else scheme.primary,
                trackColor = scheme.surfaceContainerHighest,
            )

            if (language.untranslated > 0 || language.outdated > 0 || language.orphaned > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (language.untranslated > 0) {
                        StatusPill(
                            text = "${language.untranslated} untranslated",
                            color = scheme.primary,
                            backgroundColor = scheme.primary.copy(alpha = 0.14f),
                        )
                    }
                    if (language.outdated > 0) {
                        StatusPill(
                            text = "${language.outdated} outdated",
                            color = status.yellow,
                            backgroundColor = status.yellowBg,
                        )
                    }
                    if (language.orphaned > 0) {
                        StatusPill(
                            text = "${language.orphaned} orphaned",
                            color = status.red,
                            backgroundColor = status.redBg,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddLanguageDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var localeInput by remember { mutableStateOf("") }
    val commonLocales = listOf("es", "fr", "de", "it", "pt-rBR", "ru", "zh-rCN", "ja", "ko", "ar", "hi", "bn")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = { Text("Add New Language", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Enter an Android locale code (e.g. 'es', 'fr', 'zh-rCN').",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = localeInput,
                    onValueChange = { localeInput = it.trim() },
                    placeholder = { Text("e.g. es") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = DroidlateShapes.Inner,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Common Locales",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    items(commonLocales) { loc ->
                        Surface(
                            shape = DroidlateShapes.Pill,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = { localeInput = loc },
                        ) {
                            Text(
                                text = loc,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (localeInput.isNotBlank()) onConfirm(localeInput) },
                enabled = localeInput.isNotBlank(),
                shape = DroidlateShapes.Pill,
            ) {
                Text("Create", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun DashboardHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = { Text("Dashboard Guide", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardHelpRow(
                    icon = Icons.Default.Add,
                    title = "Add Language",
                    description = "Tap '+' to add a new target locale (e.g. 'es', 'fr', 'pt-rBR').",
                )
                DashboardHelpRow(
                    icon = Icons.Default.ChevronRight,
                    title = "Translate",
                    description = "Tap any language card to open and edit strings.",
                )
                DashboardHelpRow(
                    icon = Icons.Default.Sync,
                    title = "Sync",
                    description = "Pull latest source updates from GitHub without overwriting translations.",
                )
                DashboardHelpRow(
                    icon = Icons.Default.FileDownload,
                    title = "Export",
                    description = "Package all translated strings.xml files into a ZIP archive.",
                )
                DashboardHelpRow(
                    icon = Icons.Default.Folder,
                    title = "Modules",
                    description = "Switch resource folders using the top chips in multi-module projects.",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun DashboardHelpRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
