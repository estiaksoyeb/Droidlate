package com.droidlate.app.ui.home

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.droidlate.app.R
import com.droidlate.app.core.model.IngestionState
import com.droidlate.app.core.model.ProjectInfo
import com.droidlate.app.core.model.UserProfile
import com.droidlate.app.ui.components.EmptyOrLoadingState
import com.droidlate.app.ui.components.LargeTopBar
import com.droidlate.app.ui.components.MetaChip
import com.droidlate.app.ui.components.MonogramTile
import com.droidlate.app.ui.components.SearchField
import com.droidlate.app.ui.components.SectionHeader
import com.droidlate.app.ui.components.TonalCard
import com.droidlate.app.ui.components.safeBottomInset
import com.droidlate.app.ui.theme.DroidlateShapes
import com.droidlate.app.ui.theme.LocalStatusColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onProjectSelected: (ProjectInfo) -> Unit
) {
    val context = LocalContext.current
    val urlInput by viewModel.repoUrlInput.collectAsState()
    val ingestionState by viewModel.ingestionState.collectAsState()
    val recentProjects by viewModel.recentProjects.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()

    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val appIconBitmap: ImageBitmap? = remember(context) {
        try {
            val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
                ?: context.packageManager.getApplicationIcon(context.packageName)
            val w = drawable.intrinsicWidth.coerceAtLeast(108)
            val h = drawable.intrinsicHeight.coerceAtLeast(108)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalZip(uri) { project ->
                onProjectSelected(project)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopBar(
                title = String.format("Droidlate"),
                leading = {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = "Droidlate Logo",
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                },
                actions = {
                    FilledIconButton(
                        onClick = { showProfileDialog = true },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Translator Profile", modifier = Modifier.size(22.dp))
                    }
                    FilledIconButton(
                        onClick = { showHelpDialog = true },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "How to use Droidlate", modifier = Modifier.size(22.dp))
                    }
                },
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .safeBottomInset()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Import Project card
            item {
                ImportProjectCard(
                    urlInput = urlInput,
                    context = context,
                    onUrlChanged = { viewModel.onUrlChanged(it) },
                    onDownload = {
                        viewModel.downloadRepository { project ->
                            onProjectSelected(project)
                        }
                    },
                    onOpenZip = { launchZipPicker(filePickerLauncher) },
                )
            }

            // Recent Projects Section Header
            item {
                SectionHeader(
                    title = "Recent Projects",
                    trailing = {
                        if (recentProjects.isNotEmpty()) {
                            MetaChip(text = "${recentProjects.size} cached")
                        }
                    },
                )
            }

            if (recentProjects.isEmpty()) {
                item {
                    EmptyOrLoadingState(
                        icon = Icons.Default.Folder,
                        title = "No recent projects yet",
                        message = "Paste a GitHub repository above to get started",
                        pulsing = false,
                    )
                }
            } else {
                items(recentProjects, key = { it.id }) { project ->
                    RecentProjectItem(
                        project = project,
                        onClick = {
                            viewModel.openExistingProject(project) {
                                onProjectSelected(it)
                            }
                        },
                        onDelete = { viewModel.deleteProject(project.id) },
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAboutDialog = true }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Droidlate · Created by Istiak Ahmmed Soyeb",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "estiaksoyeb/Droidlate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    // Ingestion Progress & Error Dialogs
    when (val state = ingestionState) {
        is IngestionState.Downloading -> {
            ProgressDialog(
                title = "Downloading Repository...",
                message = if (state.totalBytes > 0) {
                    "${state.bytesRead / 1024} KB / ${state.totalBytes / 1024} KB (${state.progressPercent}%)"
                } else {
                    "${state.bytesRead / 1024} KB downloaded"
                },
                progress = if (state.progressPercent >= 0) state.progressPercent / 100f else null,
            )
        }
        is IngestionState.Extracting -> {
            ProgressDialog(title = "Extracting Files", message = state.message, progress = null)
        }
        is IngestionState.Scanning -> {
            ProgressDialog(title = "Discovering Resources", message = state.message, progress = null)
        }
        is IngestionState.Error -> {
            AlertDialog(
                onDismissRequest = { viewModel.resetIngestionState() },
                title = { Text("Import Error") },
                text = { Text(state.errorMessage) },
                confirmButton = {
                    Button(onClick = { viewModel.resetIngestionState() }) {
                        Text("OK")
                    }
                },
            )
        }
        else -> Unit
    }

    if (showHelpDialog) {
        HomeHelpDialog(onDismiss = { showHelpDialog = false })
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }

    if (showProfileDialog) {
        TranslatorProfileDialog(
            initialProfile = userProfile,
            onSave = { updated ->
                viewModel.saveUserProfile(updated)
                showProfileDialog = false
            },
            onDismiss = { showProfileDialog = false },
        )
    }
}

private fun launchZipPicker(launcher: androidx.activity.result.ActivityResultLauncher<Array<String>>) {
    try {
        launcher.launch(
            arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/x-zip",
                "application/octet-stream",
                "*/*",
            )
        )
    } catch (_: Exception) {
        launcher.launch(arrayOf("*/*"))
    }
}

@Composable
private fun ImportProjectCard(
    urlInput: String,
    context: Context,
    onUrlChanged: (String) -> Unit,
    onDownload: () -> Unit,
    onOpenZip: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    TonalCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Import Project",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Enter a GitHub repository or open a local ZIP file.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            SearchField(
                value = urlInput,
                onValueChange = onUrlChanged,
                placeholder = "owner/repo  e.g. estiaksoyeb/TypeAssist",
                leadingIcon = Icons.Default.Language,
                trailing = {
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            if (clipboard.hasPrimaryClip() && clipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true) {
                                val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                                onUrlChanged(text)
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = "Paste from clipboard",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Examples",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            ) {
                items(listOf("estiaksoyeb/TypeAssist", "estiaksoyeb/Droidlate", "android/nowinandroid")) { sample ->
                    Surface(
                        shape = DroidlateShapes.Pill,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = { onUrlChanged(sample) },
                    ) {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onDownload()
                    },
                    modifier = Modifier.weight(1f),
                    shape = DroidlateShapes.Pill,
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download", fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    onClick = onOpenZip,
                    modifier = Modifier.weight(1f),
                    shape = DroidlateShapes.Pill,
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open ZIP", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun RecentProjectItem(
    project: ProjectInfo,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
        .format(Date(project.lastOpenedTimestamp))

    TonalCard(
        modifier = Modifier.clickable(onClick = onClick),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonogramTile(
                text = project.name.take(1).uppercase().ifBlank { "?" },
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                container = MaterialTheme.colorScheme.primaryContainer,
                size = 50,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = project.activeResDir.parentFile?.name?.let { "$it/res" } ?: "res/values",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                MetaChip(text = dateStr)
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete project",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ProgressDialog(
    title: String,
    message: String,
    progress: Float?
) {
    AlertDialog(
        onDismissRequest = { /* Modal, non-cancelable */ },
        shape = DroidlateShapes.BottomSheet,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {},
    )
}

@Composable
fun StepGuideItem(
    stepNumber: String,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun HomeHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = { Text("Getting Started", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HelpInstructionRow(
                    step = "1",
                    title = "Import Project",
                    detail = "Enter a GitHub repo (e.g. 'owner/repo') or open a local ZIP file.",
                )
                HelpInstructionRow(
                    step = "2",
                    title = "Translate",
                    detail = "Select a target language from your dashboard to edit strings.",
                )
                HelpInstructionRow(
                    step = "3",
                    title = "Sync",
                    detail = "Pull upstream GitHub changes without losing your translations.",
                )
                HelpInstructionRow(
                    step = "4",
                    title = "Export",
                    detail = "Download your translated strings.xml files as a ZIP archive.",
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
fun HelpInstructionRow(step: String, title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val appIconBitmap: ImageBitmap? = remember(context) {
        try {
            val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
                ?: context.packageManager.getApplicationIcon(context.packageName)
            val w = drawable.intrinsicWidth.coerceAtLeast(108)
            val h = drawable.intrinsicHeight.coerceAtLeast(108)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = "Droidlate Logo",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text("About Droidlate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "A mobile-first localization workspace for Android apps, built with Jetpack Compose & Python Chaquopy backend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = DroidlateShapes.Card,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonogramTile(
                                text = "I",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                size = 38,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Developer & Creator",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Istiak Ahmmed Soyeb",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )

                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/estiaksoyeb"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = DroidlateShapes.Pill,
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GitHub: estiaksoyeb", fontSize = 13.sp)
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        }

                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/estiaksoyeb/Droidlate"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = DroidlateShapes.Pill,
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("estiaksoyeb/Droidlate", fontSize = 13.sp)
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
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
fun TranslatorProfileDialog(
    initialProfile: UserProfile,
    onSave: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var githubUsername by remember { mutableStateOf(initialProfile.githubUsername) }
    var email by remember { mutableStateOf(initialProfile.email) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        icon = {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Translator Profile",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = DroidlateShapes.Inner,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Set your GitHub username and email. When you export translations, this info is included in the package so project maintainers can credit you for your contributions. (Optional)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedTextField(
                    value = githubUsername,
                    onValueChange = { githubUsername = it },
                    label = { Text("GitHub Username") },
                    placeholder = { Text("e.g. estiaksoyeb") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AlternateEmail,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = DroidlateShapes.Inner,
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    placeholder = { Text("e.g. author@example.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = DroidlateShapes.Inner,
                )
            }
        },
        dismissButton = {
            Row {
                if (initialProfile.githubUsername.isNotBlank() || initialProfile.email.isNotBlank()) {
                    TextButton(
                        onClick = {
                            onSave(UserProfile("", ""))
                        }
                    ) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(UserProfile(githubUsername.trim(), email.trim()))
                },
                shape = DroidlateShapes.Pill,
            ) {
                Text("Save Profile", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}
