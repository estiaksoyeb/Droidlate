package com.droidlate.app.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.droidlate.app.core.model.StringEntry
import com.droidlate.app.core.model.SuggestionItem
import com.droidlate.app.core.util.PlaceholderValidator
import com.droidlate.app.ui.components.EmptyOrLoadingState
import com.droidlate.app.ui.components.LargeTopBar
import com.droidlate.app.ui.components.MetaChip
import com.droidlate.app.ui.components.SearchField
import com.droidlate.app.ui.components.SelectableChip
import com.droidlate.app.ui.components.SlimProgressBar
import com.droidlate.app.ui.components.StatusPill
import com.droidlate.app.ui.components.safeBottomInset
import com.droidlate.app.ui.theme.DroidlateShapes
import com.droidlate.app.ui.theme.LocalStatusColors
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(
    projectId: String = "",
    langFolder: String,
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit
) {
    val strings by viewModel.strings.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val suggestionsMap by viewModel.suggestions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var activePluralBaseKey by remember { mutableStateOf<String?>(null) }
    var showEditorHelpDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(projectId, langFolder) {
        viewModel.loadStrings(projectId, langFolder)
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            scope.launch {
                snackbarHostState.showSnackbar(errorMessage ?: "An error occurred", duration = SnackbarDuration.Long)
                viewModel.clearError()
            }
        }
    }

    val filteredItems = remember(strings, selectedFilter, searchQuery) {
        viewModel.getFilteredEditorItems()
    }

    val totalCount = strings.size
    val untranslatedCount = strings.count { it.status == "untranslated" }
    val progress = if (totalCount > 0) ((totalCount - untranslatedCount) * 100) / totalCount else 100

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopBar(
                title = langFolder,
                subtitle = "$progress% translated · $untranslatedCount remaining",
                onBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { showEditorHelpDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Translation & QA Guide",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .safeBottomInset(),
        ) {
            // Progress + filters
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SlimProgressBar(progress = progress / 100f, height = 8)
                Spacer(Modifier.height(12.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(FilterCategory.entries) { cat ->
                        val count = when (cat) {
                            FilterCategory.ALL -> strings.size
                            FilterCategory.UNTRANSLATED -> strings.count { it.status == "untranslated" }
                            FilterCategory.OUTDATED -> strings.count { it.status == "outdated" }
                            FilterCategory.WARNINGS -> strings.count { it.status == "warnings" }
                            FilterCategory.ORPHANED -> strings.count { it.status == "orphaned" }
                            FilterCategory.READONLY -> strings.count { it.status == "readonly" }
                        }
                        SelectableChip(
                            selected = selectedFilter == cat,
                            onClick = { viewModel.setFilter(cat) },
                            label = cat.label,
                            count = count,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                SearchField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = "Search key or text...",
                    leadingIcon = Icons.Default.Search,
                    trailing = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                )
            }

            // Content Area
            if (isLoading && strings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filteredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyOrLoadingState(
                        icon = Icons.Default.Search,
                        title = if (searchQuery.isNotEmpty()) "No matching strings" else "No strings in this category",
                        message = "Try a different filter or search term.",
                        pulsing = false,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredItems, key = { it.key }) { item ->
                        when (item) {
                            is EditorItem.SingleString -> {
                                StringEditorCard(
                                    entry = item.entry,
                                    suggestions = suggestionsMap[item.entry.key] ?: emptyList(),
                                    onRequestSuggestions = { viewModel.fetchSuggestions(item.entry.key, item.entry.source) },
                                    onSave = { newTranslation ->
                                        viewModel.saveTranslation(item.entry.key, newTranslation, item.entry.sourceHash) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Saved '${item.entry.key}'", duration = SnackbarDuration.Short)
                                            }
                                        }
                                    },
                                    onPrune = {
                                        viewModel.pruneString(item.entry.key) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Pruned '${item.entry.key}'", duration = SnackbarDuration.Short)
                                            }
                                        }
                                    },
                                    onToggleIgnoreWarning = { key, ignore ->
                                        viewModel.toggleWarningSuppression(key, ignore)
                                    },
                                )
                            }
                            is EditorItem.PluralGroup -> {
                                PluralGroupCard(
                                    group = item,
                                    onClick = { activePluralBaseKey = item.baseKey },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (activePluralBaseKey != null) {
        val groupEntries = strings.filter { it.key.startsWith("$activePluralBaseKey#plural#") }
        PluralEditorDialog(
            baseKey = activePluralBaseKey!!,
            entries = groupEntries,
            suggestionsMap = suggestionsMap,
            onDismiss = { activePluralBaseKey = null },
            onRequestSuggestions = { key, source -> viewModel.fetchSuggestions(key, source) },
            onSaveQuantity = { key, value, hash ->
                viewModel.saveTranslation(key, value, hash) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Saved plural form", duration = SnackbarDuration.Short)
                    }
                }
            },
            onPruneQuantity = { key ->
                viewModel.pruneString(key) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Removed plural form", duration = SnackbarDuration.Short)
                    }
                }
            },
            onAddQuantity = { baseKey, qty, src, hash ->
                viewModel.addPluralQuantity(baseKey, qty, src, hash)
            },
            onToggleIgnoreWarning = { key, ignore ->
                viewModel.toggleWarningSuppression(key, ignore)
            },
        )
    }

    if (showEditorHelpDialog) {
        EditorHelpDialog(onDismiss = { showEditorHelpDialog = false })
    }
}

@Composable
fun PluralGroupCard(
    group: EditorItem.PluralGroup,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val status = LocalStatusColors.current

    Surface(
        shape = DroidlateShapes.Card,
        color = scheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = group.baseKey,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )

                StatusPill(
                    text = "PLURAL · ${group.totalCount} forms",
                    color = scheme.primary,
                    backgroundColor = scheme.primaryContainer,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = scheme.surfaceContainerHigh,
                shape = DroidlateShapes.Inner,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "English Source Forms",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    group.entries.take(3).forEach { entry ->
                        val qty = entry.key.substringAfter("#plural#", "other")
                        Text(
                            text = "• $qty: ${entry.source}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (group.entries.size > 3) {
                        Text(
                            text = "+ ${group.entries.size - 3} more forms...",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val translatedCount = group.entries.count { it.status == "translated" }
                Text(
                    text = "$translatedCount/${group.totalCount} forms translated",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (group.isAllTranslated) status.green else scheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )

                FilledTonalButton(
                    onClick = onClick,
                    shape = DroidlateShapes.Pill,
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Plurals", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PluralEditorDialog(
    baseKey: String,
    entries: List<StringEntry>,
    suggestionsMap: Map<String, List<SuggestionItem>>,
    onDismiss: () -> Unit,
    onRequestSuggestions: (key: String, source: String) -> Unit,
    onSaveQuantity: (key: String, value: String, hash: String) -> Unit,
    onPruneQuantity: (key: String) -> Unit,
    onAddQuantity: (baseKey: String, quantity: String, source: String, hash: String) -> Unit,
    onToggleIgnoreWarning: (key: String, ignore: Boolean) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val translatedCount = entries.count { it.status == "translated" }
        var showPluralHelp by remember { mutableStateOf(false) }
        val status = LocalStatusColors.current

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                LargeTopBar(
                    title = baseKey,
                    subtitle = "$translatedCount/${entries.size} forms translated",
                    onBack = onDismiss,
                    actions = {
                        IconButton(onClick = { showPluralHelp = true }) {
                            Icon(
                                imageVector = Icons.Default.HelpOutline,
                                contentDescription = "Plural Rules Guide",
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    },
                )
            },
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .safeBottomInset(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // English Source Reference
                item {
                    Surface(
                        shape = DroidlateShapes.Card,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "English Source Reference",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            entries.forEach { entry ->
                                val qty = entry.key.substringAfter("#plural#", "other")
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = DroidlateShapes.Inner,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        StatusPill(
                                            text = qty,
                                            color = MaterialTheme.colorScheme.primary,
                                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = entry.source,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Add Plural Quantity Forms
                item {
                    val allCldrQuantities = listOf("zero", "one", "two", "few", "many", "other")
                    val existingQuantities = entries.map { it.key.substringAfter("#plural#") }.toSet()
                    val missingQuantities = allCldrQuantities.filterNot { existingQuantities.contains(it) }

                    if (missingQuantities.isNotEmpty()) {
                        Surface(
                            shape = DroidlateShapes.Card,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Add Language Plural Forms",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    TextButton(
                                        onClick = { showPluralHelp = true },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    ) {
                                        Text("Rules & Info", fontSize = 11.sp)
                                    }
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 6.dp),
                                ) {
                                    items(missingQuantities) { qty ->
                                        val firstRef = entries.firstOrNull()
                                        Surface(
                                            shape = DroidlateShapes.Pill,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            onClick = {
                                                onAddQuantity(baseKey, qty, firstRef?.source ?: "", firstRef?.sourceHash ?: "")
                                            },
                                        ) {
                                            Text(
                                                text = "+ $qty",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quantity cards
                items(entries, key = { it.key }) { entry ->
                    PluralQuantityEditorCard(
                        entry = entry,
                        suggestions = suggestionsMap[entry.key] ?: emptyList(),
                        onRequestSuggestions = { onRequestSuggestions(entry.key, entry.source) },
                        onSave = { newTranslation ->
                            onSaveQuantity(entry.key, newTranslation, entry.sourceHash)
                        },
                        onDelete = {
                            onPruneQuantity(entry.key)
                        },
                        onToggleIgnoreWarning = onToggleIgnoreWarning,
                    )
                }
            }
        }

        if (showPluralHelp) {
            PluralHelpDialog(onDismiss = { showPluralHelp = false })
        }
    }
}

@Composable
fun PluralQuantityEditorCard(
    entry: StringEntry,
    suggestions: List<SuggestionItem>,
    onRequestSuggestions: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onToggleIgnoreWarning: (key: String, ignore: Boolean) -> Unit
) {
    val quantity = entry.key.substringAfter("#plural#", "other")
    var translationText by remember(entry.translation) { mutableStateOf(entry.translation) }
    val isDirty = translationText != entry.translation
    val warnings = remember(entry.source, translationText) {
        PlaceholderValidator.validate(entry.source, translationText)
    }
    val scheme = MaterialTheme.colorScheme
    val status = LocalStatusColors.current

    LaunchedEffect(entry.key) {
        if (entry.isTranslatable) {
            onRequestSuggestions()
        }
    }

    Surface(
        shape = DroidlateShapes.Card,
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = "quantity=\"$quantity\"",
                        color = scheme.onPrimaryContainer,
                        backgroundColor = scheme.primaryContainer,
                    )
                    if (quantity == "other") {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(Required fallback)",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }

                if (quantity != "other") {
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete this plural quantity",
                            tint = scheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (entry.source.isNotEmpty()) {
                Text(
                    text = "Source: ${entry.source}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = translationText,
                onValueChange = { translationText = it },
                placeholder = { Text("Translation for '$quantity'...") },
                modifier = Modifier.fillMaxWidth(),
                shape = DroidlateShapes.Inner,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(translationText) }),
            )

            if (warnings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                WarningsBlock(
                    warnings = warnings,
                    entry = entry,
                    statusColor = status.yellow,
                    statusBg = status.yellowBg,
                    onToggleIgnoreWarning = onToggleIgnoreWarning,
                )
            }

            if (suggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                SuggestionChipsRow(suggestions = suggestions, onPick = { translationText = it })
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = { onSave(translationText) },
                    enabled = isDirty,
                    shape = DroidlateShapes.Pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (entry.status == "untranslated") "Save" else "Update", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun StringEditorCard(
    entry: StringEntry,
    suggestions: List<SuggestionItem>,
    onRequestSuggestions: () -> Unit,
    onSave: (String) -> Unit,
    onPrune: () -> Unit,
    onToggleIgnoreWarning: (key: String, ignore: Boolean) -> Unit
) {
    val context = LocalContext.current
    var translationText by remember(entry.translation) { mutableStateOf(entry.translation) }
    val isDirty = translationText != entry.translation
    val warnings = remember(entry.source, translationText) {
        PlaceholderValidator.validate(entry.source, translationText)
    }
    val scheme = MaterialTheme.colorScheme
    val status = LocalStatusColors.current

    LaunchedEffect(entry.key) {
        if (entry.isTranslatable && !entry.isOrphaned) {
            onRequestSuggestions()
        }
    }

    Surface(
        shape = DroidlateShapes.Card,
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: key & status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entry.key,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val (badgeBg, badgeText, badgeColor) = when (entry.status) {
                    "translated" -> Triple(status.greenBg, "Translated", status.green)
                    "outdated" -> Triple(status.yellowBg, "Outdated", status.yellow)
                    "orphaned" -> Triple(status.redBg, "Orphaned", status.red)
                    "readonly" -> Triple(status.grayBg, "Read-only", status.gray)
                    else -> Triple(scheme.primary.copy(alpha = 0.16f), "Untranslated", scheme.primary)
                }

                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(text = badgeText, color = badgeColor, backgroundColor = badgeBg)
            }

            // Developer comment
            if (!entry.comment.isNullOrBlank() && !entry.isOrphaned) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = scheme.surfaceContainerHigh,
                    shape = DroidlateShapes.Inner,
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp).padding(top = 2.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = entry.comment,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (entry.isOrphaned) {
                // Orphaned key layout
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = status.redBg,
                        shape = DroidlateShapes.Inner,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = status.red,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Key was removed from English source XML.",
                                style = MaterialTheme.typography.bodySmall,
                                color = status.red,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    if (entry.translation.isNotEmpty()) {
                        Surface(
                            color = scheme.surfaceContainerHigh,
                            shape = DroidlateShapes.Inner,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Current XML Translation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.translation,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = onPrune,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = status.red,
                                contentColor = Color.White,
                            ),
                            shape = DroidlateShapes.Pill,
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete / Prune Key", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else if (!entry.isTranslatable) {
                // Non-translatable (read-only)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = scheme.surfaceContainerHigh,
                        shape = DroidlateShapes.Inner,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Value (Non-Translatable)",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.source,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    Text(
                        text = "This string is marked translatable=\"false\" in base XML. It does not require translation.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            } else {
                // Normal translatable string
                Column {
                    // English source reference
                    Surface(
                        color = scheme.surfaceContainerHigh,
                        shape = DroidlateShapes.Inner,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "English (Source)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.source,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Source", entry.source))
                                },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy source",
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Translation input
                    OutlinedTextField(
                        value = translationText,
                        onValueChange = { translationText = it },
                        placeholder = { Text("Enter translated text...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = DroidlateShapes.Inner,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onSave(translationText) }),
                    )

                    // Warnings
                    if (warnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        WarningsBlock(
                            warnings = warnings,
                            entry = entry,
                            statusColor = status.yellow,
                            statusBg = status.yellowBg,
                            onToggleIgnoreWarning = onToggleIgnoreWarning,
                        )
                    }

                    // Suggestions
                    if (suggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Suggestions · tap to apply",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SuggestionChipsRow(suggestions = suggestions, onPick = { translationText = it })
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = { onSave(translationText) },
                            enabled = isDirty,
                            shape = DroidlateShapes.Pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary,
                            ),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (entry.status == "untranslated") "Save Translation" else "Update", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WarningsBlock(
    warnings: List<com.droidlate.app.core.util.ValidationWarning>,
    entry: StringEntry,
    statusColor: Color,
    statusBg: Color,
    onToggleIgnoreWarning: (key: String, ignore: Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        warnings.forEach { w ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = statusColor, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(w.message, style = MaterialTheme.typography.labelSmall, color = statusColor)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry.ignoreWarnings) {
                StatusPill(text = "Warning Ignored", color = statusColor, backgroundColor = statusBg)
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = { onToggleIgnoreWarning(entry.key, false) }) {
                    Text("Re-enable", style = MaterialTheme.typography.labelSmall)
                }
            } else {
                OutlinedButton(
                    onClick = { onToggleIgnoreWarning(entry.key, true) },
                    shape = DroidlateShapes.Pill,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text("Ignore Warning", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun SuggestionChipsRow(
    suggestions: List<SuggestionItem>,
    onPick: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(suggestions) { sug ->
            Surface(
                shape = DroidlateShapes.Pill,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = { onPick(sug.text) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${sug.provider}: ${sug.text}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 220.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun EditorHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = { Text("Translation & QA Rules", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EditorHelpRuleRow(
                    rule = "Placeholders",
                    description = "Keep all format specifiers (%s, %d, %1\$s) matching the English source count.",
                )
                EditorHelpRuleRow(
                    rule = "Apostrophes",
                    description = "Escape single quotes (don\\'t) or wrap the whole string in double quotes (\"don't\").",
                )
                EditorHelpRuleRow(
                    rule = "HTML Tags",
                    description = "Tags like <b>, <i>, and <font> are preserved in XML automatically.",
                )
                EditorHelpRuleRow(
                    rule = "Plurals",
                    description = "Tap 'Edit Plurals' to customize quantity forms (one, other, few, many).",
                )
                EditorHelpRuleRow(
                    rule = "Ignore Warning",
                    description = "Tap 'Ignore Warning' if a format difference is intentional (reversible anytime).",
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
fun EditorHelpRuleRow(rule: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rule,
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

@Composable
fun PluralHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DroidlateShapes.BottomSheet,
        title = { Text("Language Plural Rules (CLDR)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Not all languages have the same number of plural forms:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                EditorHelpRuleRow(
                    rule = "English (2 forms)",
                    description = "Uses only 'one' (1 item) and 'other' (0, 2, 3+ items).",
                )
                EditorHelpRuleRow(
                    rule = "Asian Languages (1 form)",
                    description = "Languages like Chinese, Japanese, and Vietnamese only use 'other'.",
                )
                EditorHelpRuleRow(
                    rule = "Slavic & Arabic (3 to 6 forms)",
                    description = "Russian, Polish, and Ukrainian require 3-4 forms (one, few, many, other). Arabic uses all 6.",
                )
                EditorHelpRuleRow(
                    rule = "Check Your Language",
                    description = "Search online for Unicode CLDR plural rules for your language to see which exact forms are required.",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got It", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}
