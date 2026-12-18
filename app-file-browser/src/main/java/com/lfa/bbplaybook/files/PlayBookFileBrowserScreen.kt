package com.lfa.bbplaybook.files

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookBevelKey
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookKeyStyle
import com.lfa.bbplaybook.designsystem.PlayBookLightSplitPane
import com.lfa.bbplaybook.designsystem.PlayBookLightTextField
import com.lfa.bbplaybook.designsystem.PlayBookSilverHeader
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import kotlinx.coroutines.delay

private sealed interface FileDialogState {
    data class NewFolder(val name: String = "", val error: String? = null) : FileDialogState
    data class NewNote(val title: String = "", val content: String = "", val error: String? = null) : FileDialogState
    data class Rename(val entry: PlayBookFileEntry, val newName: String, val error: String? = null) : FileDialogState
    data class ConfirmDelete(val entry: PlayBookFileEntry) : FileDialogState
}

@Composable
fun PlayBookFileBrowserScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    var allEntries by remember(context) { mutableStateOf(FileBrowserCatalog.loadEntries(context)) }

    var currentPath by remember { mutableStateOf(StorageLocation.DOCUMENTS.path) }
    var searchQuery by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf(FileViewMode.LIST) }
    var sortField by remember { mutableStateOf(FileSortField.NAME) }
    var inspectorExpanded by remember { mutableStateOf(true) }
    var selectedEntryId by remember { mutableStateOf<String?>("doc-md-1") }
    var activeDialog by remember { mutableStateOf<FileDialogState?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3800L)
            statusBanner = null
        }
    }

    fun reloadEntries(selectId: String? = selectedEntryId) {
        val refreshed = FileBrowserCatalog.loadEntries(context)
        allEntries = refreshed
        selectedEntryId = if (selectId != null && refreshed.any { it.id == selectId }) {
            selectId
        } else {
            refreshed.firstOrNull { it.parentPath == currentPath && !it.isDirectory }?.id
                ?: refreshed.firstOrNull { it.parentPath == currentPath }?.id
        }
    }

    val visibleEntries = remember(allEntries, currentPath, searchQuery, sortField) {
        val trimmedQuery = searchQuery.trim()
        val baseList = if (trimmedQuery.isEmpty()) {
            allEntries.filter { it.parentPath == currentPath }
        } else {
            allEntries.filter { entry ->
                (entry.parentPath == currentPath || entry.fullPath.startsWith("$currentPath/")) &&
                    (entry.name.contains(trimmedQuery, ignoreCase = true) ||
                        entry.mimeType.contains(trimmedQuery, ignoreCase = true))
            }
        }

        val comparator = when (sortField) {
            FileSortField.NAME -> compareByDescending<PlayBookFileEntry> { it.isDirectory }
                .thenBy { it.name.lowercase() }
            FileSortField.SIZE -> compareByDescending<PlayBookFileEntry> { it.isDirectory }
                .thenByDescending { it.sizeBytes }
            FileSortField.MODIFIED -> compareByDescending<PlayBookFileEntry> { it.isDirectory }
                .thenByDescending { it.modifiedTimestamp }
        }
        baseList.sortedWith(comparator)
    }

    val selectedEntry = remember(allEntries, visibleEntries, selectedEntryId) {
        visibleEntries.firstOrNull { it.id == selectedEntryId }
            ?: allEntries.firstOrNull { it.id == selectedEntryId }
    }

    val headerBreadcrumbTitle = remember(currentPath) {
        currentPath.removePrefix("/").replace("/", " / ")
    }

    val headerSubtitle = remember(visibleEntries, searchQuery, currentPath) {
        val folders = visibleEntries.count { it.isDirectory }
        val files = visibleEntries.size - folders
        val writableTag = if (FileBrowserCatalog.isWritablePath(currentPath)) " • Writable" else ""
        val base = "$files file${if (files == 1) "" else "s"}, $folders folder${if (folders == 1) "" else "s"}$writableTag"
        if (searchQuery.isBlank()) base else "$base • Filter: \"$searchQuery\""
    }

    val canNavigateUp = currentPath != FileBrowserCatalog.ROOT_PATH

    fun navigateToPath(targetPath: String) {
        currentPath = targetPath
        searchQuery = ""
        val firstFileInTarget = allEntries.firstOrNull { it.parentPath == targetPath && !it.isDirectory }
        selectedEntryId = firstFileInTarget?.id
    }

    fun shareFileEntry(entry: PlayBookFileEntry) {
        val payload = FileBrowserCatalog.buildSharePayload(entry)
        val launched = runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, entry.name)
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            val chooser = Intent.createChooser(sendIntent, "Share ${entry.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
        statusBanner = if (launched) {
            "Sharing \"${entry.name}\"..."
        } else {
            "Unable to launch Android Share Sheet"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperOffWhite)
    ) {
        PlayBookLightSplitPane(
            leftWeight = 0.28f,
            leftContent = {
                StorageLocationsSidebar(
                    currentPath = currentPath,
                    allEntries = allEntries,
                    onSelectLocation = { location ->
                        navigateToPath(location.path)
                    },
                    onMinimize = onMinimize
                )
            },
            rightContent = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlayBookColors.PaperWhite)
                ) {
                    PlayBookSilverHeader(
                        title = headerBreadcrumbTitle,
                        subtitle = headerSubtitle,
                        actions = {
                            PlayBookLightTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = "Search files...",
                                singleLine = true,
                                modifier = Modifier
                                    .width(164.dp)
                                    .height(34.dp)
                            )
                            PlayBookBrowserIconButton(
                                icon = Icons.Filled.ArrowUpward,
                                contentDescription = "Up One Level",
                                enabled = canNavigateUp,
                                onClick = {
                                    navigateToPath(FileBrowserCatalog.parentPathOf(currentPath))
                                }
                            )
                            PlayBookViewModeToggle(
                                mode = viewMode,
                                onSelect = { viewMode = it }
                            )
                            PlayBookBrowserIconButton(
                                icon = Icons.Filled.Info,
                                contentDescription = "Toggle Inspector",
                                active = inspectorExpanded,
                                onClick = { inspectorExpanded = !inspectorExpanded }
                            )
                        }
                    )

                    BreadcrumbNavigationStrip(
                        currentPath = currentPath,
                        sortField = sortField,
                        onNavigateUp = {
                            if (canNavigateUp) {
                                navigateToPath(FileBrowserCatalog.parentPathOf(currentPath))
                            }
                        },
                        onNavigatePath = { path -> navigateToPath(path) },
                        onCycleSort = {
                            val values = FileSortField.entries
                            sortField = values[(sortField.ordinal + 1) % values.size]
                        },
                        onNewFolder = {
                            activeDialog = FileDialogState.NewFolder()
                        },
                        onNewNoteFile = {
                            activeDialog = FileDialogState.NewNote()
                        }
                    )

                    if (statusBanner != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFE8F3FC))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                color = PlayBookColors.PlayBookRoyalBlue,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        PlayBookDivider(color = PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.35f))
                    }

                    // Dual Content Area: File List/Grid + Collapsible Light Inspector Strip
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            when (viewMode) {
                                FileViewMode.GRID -> {
                                    FileGridContent(
                                        entries = visibleEntries,
                                        selectedId = selectedEntry?.id,
                                        onSelectEntry = { entry ->
                                            selectedEntryId = entry.id
                                            inspectorExpanded = true
                                        },
                                        onOpenFolder = { folder ->
                                            navigateToPath(folder.fullPath)
                                        }
                                    )
                                }

                                FileViewMode.LIST -> {
                                    FileListContent(
                                        entries = visibleEntries,
                                        selectedId = selectedEntry?.id,
                                        onSelectEntry = { entry ->
                                            selectedEntryId = entry.id
                                            inspectorExpanded = true
                                        },
                                        onOpenFolder = { folder ->
                                            navigateToPath(folder.fullPath)
                                        }
                                    )
                                }
                            }
                        }

                        if (inspectorExpanded) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(PlayBookColors.LightBorder)
                            )
                            FileInspectorPanel(
                                selectedEntry = selectedEntry,
                                onCloseInspector = { inspectorExpanded = false },
                                onOpenFolder = { folder ->
                                    navigateToPath(folder.fullPath)
                                },
                                onRenameEntry = { entry ->
                                    activeDialog = FileDialogState.Rename(entry = entry, newName = entry.name)
                                },
                                onDeleteEntry = { entry ->
                                    activeDialog = FileDialogState.ConfirmDelete(entry = entry)
                                },
                                onShareEntry = { entry ->
                                    shareFileEntry(entry)
                                }
                            )
                        }
                    }
                }
            }
        )

        // Authentic PlayBook OS 2.0 Brushed Silver Modal Dialogs for Real Disk I/O
        when (val dialog = activeDialog) {
            is FileDialogState.NewFolder -> {
                val targetLabel = if (FileBrowserCatalog.isWritablePath(currentPath)) {
                    currentPath
                } else {
                    "${FileBrowserCatalog.APP_LOCAL_MOUNT} (My Files)"
                }
                PlayBookFileModalDialog(
                    title = "New Local Folder",
                    subtitle = "Location: $targetLabel",
                    icon = Icons.Filled.CreateNewFolder,
                    confirmLabel = "Create Folder",
                    onDismiss = { activeDialog = null },
                    onConfirm = {
                        FileBrowserCatalog.createLocalFolder(context, currentPath, dialog.name)
                            .onSuccess { (parentVirtual, createdId) ->
                                currentPath = parentVirtual
                                searchQuery = ""
                                reloadEntries(selectId = createdId)
                                inspectorExpanded = true
                                activeDialog = null
                                statusBanner = "Created folder \"${FileBrowserCatalog.sanitizeFileName(dialog.name)}\" on disk"
                            }
                            .onFailure { err ->
                                activeDialog = dialog.copy(error = err.message ?: "Unable to create folder.")
                            }
                    }
                ) {
                    if (dialog.error != null) {
                        ModalErrorBanner(dialog.error)
                    }
                    Text(
                        text = "FOLDER NAME",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        fontSize = 10.sp
                    )
                    PlayBookLightTextField(
                        value = dialog.name,
                        onValueChange = { activeDialog = dialog.copy(name = it, error = null) },
                        placeholder = "e.g. Project_Notes",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is FileDialogState.NewNote -> {
                val targetLabel = if (FileBrowserCatalog.isWritablePath(currentPath)) {
                    currentPath
                } else {
                    "${FileBrowserCatalog.APP_LOCAL_MOUNT} (My Files)"
                }
                PlayBookFileModalDialog(
                    title = "New Local Note File (.txt)",
                    subtitle = "Location: $targetLabel",
                    icon = Icons.AutoMirrored.Filled.NoteAdd,
                    confirmLabel = "Save File",
                    onDismiss = { activeDialog = null },
                    onConfirm = {
                        FileBrowserCatalog.createLocalNoteFile(
                            context = context,
                            virtualParentPath = currentPath,
                            rawTitle = dialog.title,
                            content = dialog.content
                        ).onSuccess { (parentVirtual, createdId) ->
                            currentPath = parentVirtual
                            searchQuery = ""
                            reloadEntries(selectId = createdId)
                            inspectorExpanded = true
                            activeDialog = null
                            statusBanner = "Saved note file to local storage"
                        }.onFailure { err ->
                            activeDialog = dialog.copy(error = err.message ?: "Unable to save note file.")
                        }
                    }
                ) {
                    if (dialog.error != null) {
                        ModalErrorBanner(dialog.error)
                    }
                    Text(
                        text = "FILE TITLE (.TXT)",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        fontSize = 10.sp
                    )
                    PlayBookLightTextField(
                        value = dialog.title,
                        onValueChange = { activeDialog = dialog.copy(title = it, error = null) },
                        placeholder = "e.g. Waterloo_Field_Notes.txt",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "CONTENT",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        fontSize = 10.sp
                    )
                    PlayBookLightTextField(
                        value = dialog.content,
                        onValueChange = { activeDialog = dialog.copy(content = it) },
                        placeholder = "Type note contents to save directly to disk...",
                        singleLine = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    )
                }
            }

            is FileDialogState.Rename -> {
                PlayBookFileModalDialog(
                    title = "Rename ${if (dialog.entry.isDirectory) "Folder" else "File"}",
                    subtitle = dialog.entry.fullPath,
                    icon = Icons.Filled.DriveFileRenameOutline,
                    confirmLabel = "Rename",
                    onDismiss = { activeDialog = null },
                    onConfirm = {
                        FileBrowserCatalog.renameLocalEntry(context, dialog.entry, dialog.newName)
                            .onSuccess { renamedId ->
                                reloadEntries(selectId = renamedId)
                                activeDialog = null
                                statusBanner = "Renamed to \"${FileBrowserCatalog.sanitizeFileName(dialog.newName)}\""
                            }
                            .onFailure { err ->
                                activeDialog = dialog.copy(error = err.message ?: "Rename failed.")
                            }
                    }
                ) {
                    if (dialog.error != null) {
                        ModalErrorBanner(dialog.error)
                    }
                    Text(
                        text = "NEW NAME",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        fontSize = 10.sp
                    )
                    PlayBookLightTextField(
                        value = dialog.newName,
                        onValueChange = { activeDialog = dialog.copy(newName = it, error = null) },
                        placeholder = "Enter new name...",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is FileDialogState.ConfirmDelete -> {
                PlayBookFileModalDialog(
                    title = "Delete from Local Storage",
                    subtitle = dialog.entry.fullPath,
                    icon = Icons.Filled.Delete,
                    confirmLabel = "Delete",
                    destructive = true,
                    onDismiss = { activeDialog = null },
                    onConfirm = {
                        FileBrowserCatalog.deleteLocalEntry(context, dialog.entry)
                            .onSuccess {
                                if (currentPath == dialog.entry.fullPath || currentPath.startsWith("${dialog.entry.fullPath}/")) {
                                    currentPath = dialog.entry.parentPath
                                }
                                reloadEntries(selectId = null)
                                activeDialog = null
                                statusBanner = "Deleted \"${dialog.entry.name}\" from disk"
                            }
                            .onFailure { err ->
                                activeDialog = null
                                statusBanner = err.message ?: "Failed to delete item"
                            }
                    }
                ) {
                    Text(
                        text = "Permanently delete \"${dialog.entry.name}\"${if (dialog.entry.isDirectory) " and all files inside it" else ""} from App Local Storage?",
                        color = PlayBookColors.InkPrimary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            null -> Unit
        }
    }
}

@Composable
private fun ModalErrorBanner(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFFDECEC))
            .border(1.dp, PlayBookColors.PlayBookRed.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = message,
            color = PlayBookColors.PlayBookRed,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PlayBookFileModalDialog(
    title: String,
    subtitle: String,
    icon: ImageVector,
    confirmLabel: String,
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 360.dp, max = 480.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PlayBookColors.PaperWhite)
                .border(1.5.dp, PlayBookColors.PlayBookRoyalBlue, RoundedCornerShape(8.dp))
                .clickable(enabled = false, onClick = {})
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (destructive) PlayBookColors.PlayBookRed else PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = PlayBookColors.InkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = PlayBookColors.InkSecondary,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close Dialog",
                    tint = PlayBookColors.InkSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onDismiss)
                )
            }
            PlayBookDivider(color = PlayBookColors.LightBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
            PlayBookDivider(color = PlayBookColors.LightBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PlayBookColors.PaperOffWhite)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayBookBevelKey(
                    label = "Cancel",
                    onClick = onDismiss,
                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                    fontSize = 12.sp,
                    cornerRadius = 5.dp,
                    modifier = Modifier
                        .width(84.dp)
                        .height(34.dp)
                )
                if (destructive) {
                    PlayBookBevelKey(
                        label = confirmLabel,
                        onClick = onConfirm,
                        style = PlayBookKeyStyle.CLEAR_COPPER,
                        fontSize = 12.sp,
                        cornerRadius = 5.dp,
                        modifier = Modifier
                            .width(96.dp)
                            .height(34.dp)
                    )
                } else {
                    PlayBookBevelButton(
                        text = confirmLabel,
                        accent = false,
                        onClick = onConfirm,
                        modifier = Modifier.width(116.dp)
                    )
                }
            }
        }
    }
}
