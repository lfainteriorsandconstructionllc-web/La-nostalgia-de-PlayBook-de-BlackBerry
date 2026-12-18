package com.lfa.bbplaybook.files

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import java.util.Locale

fun FileType.accentColor(): Color = when (this) {
    FileType.FOLDER -> PlayBookColors.PlayBookRoyalBlue
    FileType.TEXT -> Color(0xFF3E6F9E)
    FileType.MARKDOWN -> Color(0xFF1A84C4)
    FileType.CSV -> Color(0xFF1E8A4C)
    FileType.PDF -> PlayBookColors.PlayBookRed
    FileType.DOCUMENT -> Color(0xFF2568B8)
    FileType.IMAGE -> Color(0xFF158A78)
    FileType.AUDIO -> Color(0xFFD47B14)
    FileType.VIDEO -> Color(0xFFC95322)
    FileType.ARCHIVE -> PlayBookColors.PlayBookOrange
    FileType.PACKAGE -> PlayBookColors.PlayBookRoyalBlue
    FileType.BINARY -> PlayBookColors.InkSecondary
}

fun FileType.iconVector(): ImageVector = when (this) {
    FileType.FOLDER -> Icons.Filled.Folder
    FileType.TEXT, FileType.MARKDOWN, FileType.DOCUMENT -> Icons.Filled.Description
    FileType.CSV -> Icons.Filled.TableChart
    FileType.PDF -> Icons.Filled.PictureAsPdf
    FileType.IMAGE -> Icons.Filled.Image
    FileType.AUDIO -> Icons.Filled.AudioFile
    FileType.VIDEO -> Icons.Filled.VideoFile
    FileType.ARCHIVE -> Icons.Filled.Archive
    FileType.PACKAGE -> Icons.Filled.Inventory2
    FileType.BINARY -> Icons.AutoMirrored.Filled.InsertDriveFile
}

fun StorageLocation.iconVector(): ImageVector = when (this) {
    StorageLocation.INTERNAL_STORAGE -> Icons.Filled.Storage
    StorageLocation.MY_FILES -> Icons.Filled.FolderOpen
    StorageLocation.DOCUMENTS -> Icons.Filled.Description
    StorageLocation.DOWNLOADS -> Icons.Filled.Download
    StorageLocation.PICTURES -> Icons.Filled.Image
    StorageLocation.MUSIC -> Icons.Filled.LibraryMusic
    StorageLocation.VIDEOS -> Icons.Filled.Movie
    StorageLocation.ARCHIVES -> Icons.Filled.Archive
}

@Composable
fun PlayBookFileIcon(
    fileType: FileType,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val accent = fileType.accentColor()
    val isFolder = fileType == FileType.FOLDER

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isFolder) {
                    Brush.verticalGradient(
                        listOf(Color(0xFFE3F1FD), Color(0xFFCDE5FA))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(PlayBookColors.PaperWhite, accent.copy(alpha = 0.12f))
                    )
                }
            )
            .border(
                1.dp,
                if (isFolder) PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.55f) else accent.copy(alpha = 0.45f),
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(4f, 1.5f),
                end = Offset(this.size.width - 4f, 1.5f),
                strokeWidth = 1.2f
            )
        }
        Icon(
            imageVector = fileType.iconVector(),
            contentDescription = fileType.badge,
            tint = accent,
            modifier = Modifier.size(size * 0.54f)
        )
        if (size >= 38.dp && !isFolder) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
                    .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
            ) {
                Text(
                    text = fileType.badge,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun PlayBookBrowserIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
    size: Dp = 34.dp,
    modifier: Modifier = Modifier
) {
    val bgBrush = when {
        !enabled -> Brush.verticalGradient(listOf(PlayBookColors.PaperOffWhite, PlayBookColors.SidebarSilver))
        active -> Brush.verticalGradient(listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C)))
        else -> Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, Color(0xFFE4EAF1), PlayBookColors.ChromeToolbarBottom))
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(5.dp))
            .background(bgBrush)
            .border(
                1.dp,
                when {
                    !enabled -> PlayBookColors.LightBorder.copy(alpha = 0.7f)
                    active -> Color(0xFF0E4578)
                    else -> Color(0xFF9AA7B6)
                },
                RoundedCornerShape(5.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> PlayBookColors.InkMuted.copy(alpha = 0.6f)
                active -> Color.White
                else -> PlayBookColors.InkPrimary
            },
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun PlayBookViewModeToggle(
    mode: FileViewMode,
    onSelect: (FileViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFFC4CEDB))
            .border(1.dp, Color(0xFF9AA6B5), RoundedCornerShape(5.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileViewMode.entries.forEach { option ->
            val selected = option == mode
            val icon = if (option == FileViewMode.GRID) Icons.Filled.GridView else Icons.AutoMirrored.Filled.ViewList
            Row(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (selected) {
                            Brush.verticalGradient(
                                listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C))
                            )
                        } else {
                            Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarTop))
                        }
                    )
                    .border(
                        0.8.dp,
                        if (selected) Color(0xFF0E4578) else PlayBookColors.LightBorder,
                        RoundedCornerShape(4.dp)
                    )
                    .clickable { onSelect(option) }
                    .padding(horizontal = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = option.label,
                    tint = if (selected) Color.White else PlayBookColors.InkPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = option.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) Color.White else PlayBookColors.InkPrimary
                )
            }
        }
    }
}

@Composable
fun StorageLocationsSidebar(
    currentPath: String,
    allEntries: List<PlayBookFileEntry>,
    onSelectLocation: (StorageLocation) -> Unit,
    onMinimize: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.SidebarSilver)
    ) {
        // Sidebar Brushed Silver Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(
                    Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = null,
                tint = PlayBookColors.PlayBookRoyalBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "File Manager",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkPrimary,
                modifier = Modifier.weight(1f)
            )
            PlayBookBrowserIconButton(
                icon = Icons.Filled.CloseFullscreen,
                contentDescription = "Minimize File Browser",
                onClick = onMinimize,
                size = 28.dp
            )
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)

        // Storage Locations Tree on SidebarSilver
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "LOCATIONS",
                style = PlayBookTypography.SectionCap,
                color = PlayBookColors.PlayBookRoyalBlue,
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )

            StorageLocation.entries.forEach { location ->
                val isActive = if (location == StorageLocation.INTERNAL_STORAGE) {
                    currentPath == StorageLocation.INTERNAL_STORAGE.path
                } else {
                    currentPath == location.path || currentPath.startsWith("${location.path}/")
                }

                val itemCount = allEntries.count { it.parentPath == location.path }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (isActive) {
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF3E9CE6), PlayBookColors.PlayBookRoyalBlue)
                                )
                            } else {
                                Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .border(
                            width = if (isActive) 1.dp else 0.dp,
                            color = if (isActive) Color(0xFF145E9C) else Color.Transparent,
                            shape = RoundedCornerShape(5.dp)
                        )
                        .clickable { onSelectLocation(location) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = location.iconVector(),
                        contentDescription = location.label,
                        tint = if (isActive) Color.White else PlayBookColors.PlayBookRoyalBlue,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = location.label,
                        fontSize = 13.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) Color.White else PlayBookColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isActive) Color.White.copy(alpha = 0.25f) else PlayBookColors.PaperWhite
                            )
                            .border(
                                width = if (isActive) 0.dp else 0.8.dp,
                                color = if (isActive) Color.Transparent else PlayBookColors.LightBorder,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = itemCount.toString(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) Color.White else PlayBookColors.InkSecondary
                        )
                    }
                }
            }
        }

        PlayBookDivider(color = PlayBookColors.LightBorder)

        // Bottom Light Storage Usage Bar Panel (14.2 GB / 64 GB)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PlayBookColors.PaperOffWhite)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "STORAGE USAGE",
                    style = PlayBookTypography.SectionCap,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    fontSize = 10.sp
                )
                Text(
                    text = "22%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlayBookColors.PlayBookRoyalBlue
                )
            }

            // Custom Canvas segmented storage usage bar on light recessed silver track
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                drawRoundRect(
                    color = Color(0xFFD2DBE6),
                    size = size,
                    cornerRadius = radius
                )
                val usedFraction = 14.2f / 64f
                val docsW = size.width * (4.1f / 64f)
                val mediaW = size.width * (6.8f / 64f)
                val archiveW = size.width * (3.3f / 64f)

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue)
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(docsW.coerceAtLeast(4f), size.height),
                    cornerRadius = radius
                )
                drawRect(
                    color = Color(0xFF1F8E50),
                    topLeft = Offset(docsW, 0f),
                    size = Size(mediaW, size.height)
                )
                drawRoundRect(
                    color = PlayBookColors.PlayBookOrange,
                    topLeft = Offset(docsW + mediaW, 0f),
                    size = Size(archiveW.coerceAtLeast(4f), size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(2f, 1.5f),
                    end = Offset((size.width * usedFraction).coerceAtLeast(6f), 1.5f),
                    strokeWidth = 1.2f
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "14.2 GB / 64 GB",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlayBookColors.InkPrimary
                )
                Text(
                    text = "49.8 GB free",
                    fontSize = 11.sp,
                    color = PlayBookColors.InkSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StorageLegendDot(color = PlayBookColors.PlayBookRoyalBlue, label = "Docs")
                StorageLegendDot(color = Color(0xFF1F8E50), label = "Media")
                StorageLegendDot(color = PlayBookColors.PlayBookOrange, label = "Archives")
            }
        }
    }
}

@Composable
private fun StorageLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = PlayBookColors.InkSecondary
        )
    }
}

@Composable
fun BreadcrumbNavigationStrip(
    currentPath: String,
    sortField: FileSortField,
    onNavigateUp: () -> Unit,
    onNavigatePath: (String) -> Unit,
    onCycleSort: () -> Unit,
    onNewFolder: () -> Unit = {},
    onNewNoteFile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val segments = FileBrowserCatalog.breadcrumbSegments(currentPath)
    val canGoUp = currentPath != FileBrowserCatalog.ROOT_PATH

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(PlayBookColors.PaperOffWhite)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayBookBrowserIconButton(
                icon = Icons.Filled.ArrowUpward,
                contentDescription = "Up Folder",
                onClick = onNavigateUp,
                enabled = canGoUp,
                size = 26.dp
            )
            Spacer(modifier = Modifier.width(8.dp))

            // Clickable horizontal breadcrumb path
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                segments.forEachIndexed { idx, (label, path) ->
                    val isTail = idx == segments.lastIndex
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isTail) Color(0xFFE3F1FD)
                                else PlayBookColors.PaperWhite
                            )
                            .border(
                                width = 1.dp,
                                color = if (isTail) PlayBookColors.PlayBookRoyalBlue
                                else PlayBookColors.LightBorder,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { onNavigatePath(path) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isTail) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTail) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkPrimary,
                            maxLines = 1
                        )
                    }
                    if (!isTail) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = PlayBookColors.InkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Real local storage action chips: + Folder | + Note
            PlayBookCompactActionChip(
                icon = Icons.Filled.CreateNewFolder,
                label = "+ Folder",
                accent = false,
                onClick = onNewFolder
            )
            Spacer(modifier = Modifier.width(6.dp))
            PlayBookCompactActionChip(
                icon = Icons.AutoMirrored.Filled.NoteAdd,
                label = "+ Note",
                accent = true,
                onClick = onNewNoteFile
            )
            Spacer(modifier = Modifier.width(6.dp))

            // Sort chip
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(PlayBookColors.PaperWhite)
                    .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                    .clickable(onClick = onCycleSort)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Sort: ${sortField.label}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.InkPrimary
                )
            }
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)
    }
}

@Composable
internal fun PlayBookCompactActionChip(
    icon: ImageVector,
    label: String,
    accent: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    val bgBrush = when {
        destructive -> Brush.verticalGradient(listOf(Color(0xFFE85A4F), PlayBookColors.PlayBookRed, Color(0xFFA2261E)))
        accent -> Brush.verticalGradient(listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C)))
        else -> Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, Color(0xFFE4EAF1), PlayBookColors.ChromeToolbarBottom))
    }
    val borderColor = when {
        destructive -> Color(0xFF7B1B14)
        accent -> Color(0xFF0E4578)
        else -> Color(0xFF9AA7B6)
    }
    val contentColor = if (accent || destructive) Color.White else PlayBookColors.InkPrimary
    Row(
        modifier = modifier
            .height(26.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun FileGridContent(
    entries: List<PlayBookFileEntry>,
    selectedId: String?,
    onSelectEntry: (PlayBookFileEntry) -> Unit,
    onOpenFolder: (PlayBookFileEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) {
        EmptyFolderPlaceholder(modifier = modifier)
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 132.dp),
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(entries, key = { it.id }) { entry ->
            val selected = entry.id == selectedId
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (selected) {
                            Brush.verticalGradient(listOf(Color(0xFFEAF4FD), Color(0xFFD9ECFC)))
                        } else {
                            Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.PaperOffWhite))
                        }
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder,
                        shape = RoundedCornerShape(7.dp)
                    )
                    .clickable {
                        if (entry.isDirectory) {
                            onOpenFolder(entry)
                        } else {
                            onSelectEntry(entry)
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    PlayBookFileIcon(
                        fileType = entry.fileType,
                        size = 46.dp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    if (entry.isDirectory && entry.realFilePath != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(PlayBookColors.PaperWhite)
                                .border(0.8.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                                .clickable { onSelectEntry(entry) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "Inspect Folder",
                                tint = PlayBookColors.PlayBookRoyalBlue,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Text(
                    text = entry.name,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected || entry.isDirectory) FontWeight.Bold else FontWeight.Medium,
                    color = PlayBookColors.InkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
                Text(
                    text = if (entry.isDirectory) "Folder" else entry.formattedSize(),
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun FileListContent(
    entries: List<PlayBookFileEntry>,
    selectedId: String?,
    onSelectEntry: (PlayBookFileEntry) -> Unit,
    onOpenFolder: (PlayBookFileEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) {
        EmptyFolderPlaceholder(modifier = modifier)
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        // List table header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(PlayBookColors.SidebarSilver)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NAME",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkSecondary,
                letterSpacing = 0.8.sp,
                modifier = Modifier.weight(0.52f)
            )
            Text(
                text = "TYPE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkSecondary,
                letterSpacing = 0.8.sp,
                modifier = Modifier.weight(0.14f)
            )
            Text(
                text = "SIZE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkSecondary,
                letterSpacing = 0.8.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.14f)
            )
            Text(
                text = "MODIFIED",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkSecondary,
                letterSpacing = 0.8.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.20f)
            )
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            itemsIndexed(entries, key = { _, item -> item.id }) { index, entry ->
                val selected = entry.id == selectedId
                val rowBg = when {
                    selected -> Color(0xFFE6F3FD)
                    index % 2 == 0 -> PlayBookColors.PaperWhite
                    else -> Color(0xFFF7F9FC)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(rowBg)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) PlayBookColors.PlayBookRoyalBlue else Color.Transparent
                        )
                        .clickable {
                            if (entry.isDirectory) {
                                onOpenFolder(entry)
                            } else {
                                onSelectEntry(entry)
                            }
                        }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(0.52f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayBookFileIcon(
                            fileType = entry.fileType,
                            size = 30.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = entry.name,
                            fontSize = 13.sp,
                            fontWeight = if (selected || entry.isDirectory) FontWeight.Bold else FontWeight.Medium,
                            color = PlayBookColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (entry.isDirectory && entry.realFilePath != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(PlayBookColors.PaperOffWhite)
                                    .border(0.8.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                                    .clickable { onSelectEntry(entry) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "Inspect Folder",
                                    tint = PlayBookColors.PlayBookRoyalBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = entry.fileType.badge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = entry.fileType.accentColor(),
                        modifier = Modifier.weight(0.14f)
                    )
                    Text(
                        text = entry.formattedSize(),
                        fontSize = 11.5.sp,
                        color = PlayBookColors.InkSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.14f)
                    )
                    Text(
                        text = entry.modifiedTimestamp,
                        fontSize = 11.sp,
                        color = PlayBookColors.InkMuted,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.20f)
                    )
                }
                PlayBookDivider(color = PlayBookColors.LightBorder.copy(alpha = 0.65f))
            }
        }
    }
}

@Composable
private fun EmptyFolderPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = null,
                tint = PlayBookColors.InkMuted,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "No matching files in this folder",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PlayBookColors.InkPrimary
            )
            Text(
                text = "Try clearing the search query or selecting another location.",
                fontSize = 11.sp,
                color = PlayBookColors.InkSecondary
            )
        }
    }
}

@Composable
fun FileInspectorPanel(
    selectedEntry: PlayBookFileEntry?,
    onCloseInspector: () -> Unit,
    onOpenFolder: (PlayBookFileEntry) -> Unit,
    onRenameEntry: (PlayBookFileEntry) -> Unit = {},
    onDeleteEntry: (PlayBookFileEntry) -> Unit = {},
    onShareEntry: (PlayBookFileEntry) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(268.dp)
            .fillMaxHeight()
            .background(PlayBookColors.PaperOffWhite)
    ) {
        // Light Brushed Silver Inspector Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = PlayBookColors.PlayBookRoyalBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "INSPECTOR & PREVIEW",
                style = PlayBookTypography.SectionCap,
                color = PlayBookColors.PlayBookRoyalBlue,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Collapse Inspector",
                tint = PlayBookColors.InkPrimary,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onCloseInspector)
            )
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)

        if (selectedEntry == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                        contentDescription = null,
                        tint = PlayBookColors.InkMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Select a file to inspect",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlayBookColors.InkPrimary
                    )
                    Text(
                        text = "View full path, MIME type, timestamps, and live snippets for .txt, .md, and .csv documents.",
                        fontSize = 11.sp,
                        color = PlayBookColors.InkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Hero icon & filename
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayBookFileIcon(
                        fileType = selectedEntry.fileType,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedEntry.name,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.InkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${selectedEntry.fileType.badge} • ${selectedEntry.formattedSize()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = selectedEntry.fileType.accentColor()
                        )
                    }
                }

                PlayBookDivider(color = PlayBookColors.LightBorder)

                // Crisp White Bordered Metadata Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(PlayBookColors.PaperWhite)
                        .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    InspectorMetaRow("FULL PATH", selectedEntry.fullPath)
                    InspectorMetaRow("SIZE", if (selectedEntry.isDirectory) "Directory" else "${selectedEntry.formattedSize()} (${selectedEntry.sizeBytes} bytes)")
                    InspectorMetaRow("MIME TYPE", selectedEntry.mimeType)
                    InspectorMetaRow("MODIFIED", selectedEntry.modifiedTimestamp)
                    InspectorMetaRow("VOLUME", if (selectedEntry.isDeviceLocal) "My Files (Writable Local Disk)" else "PlayBook 64GB Flash")
                }

                if (selectedEntry.isDirectory) {
                    PlayBookBevelButton(
                        text = "Open Folder",
                        onClick = { onOpenFolder(selectedEntry) },
                        accent = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // File Operations Bar: Share + (Rename / Delete for real writable disk entries)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayBookCompactActionChip(
                        icon = Icons.Filled.Share,
                        label = "Share",
                        accent = true,
                        onClick = { onShareEntry(selectedEntry) },
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedEntry.isDeviceLocal && selectedEntry.realFilePath != null) {
                        PlayBookCompactActionChip(
                            icon = Icons.Filled.DriveFileRenameOutline,
                            label = "Rename",
                            onClick = { onRenameEntry(selectedEntry) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (selectedEntry.isDeviceLocal && selectedEntry.realFilePath != null) {
                    PlayBookCompactActionChip(
                        icon = Icons.Filled.Delete,
                        label = if (selectedEntry.isDirectory) "Delete Folder from Disk" else "Delete File from Disk",
                        destructive = true,
                        onClick = { onDeleteEntry(selectedEntry) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Inline Light Markdown / Text Preview for .txt / .md / .csv
                if (selectedEntry.supportsTextPreview) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "TEXT PREVIEW",
                                style = PlayBookTypography.SectionCap,
                                color = PlayBookColors.PlayBookRoyalBlue,
                                fontSize = 10.sp
                            )
                            Text(
                                text = selectedEntry.fileType.badge,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlayBookColors.PlayBookRoyalBlue
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(PlayBookColors.PaperWhite)
                                .border(1.dp, PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = selectedEntry.textPreview ?: "(No preview text available)",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp,
                                color = PlayBookColors.InkPrimary
                            )
                        }
                    }
                } else if (!selectedEntry.isDirectory) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Binary ${selectedEntry.fileType.badge.lowercase(Locale.US)} payload. Inline text snippet preview is available for .txt, .md, and .csv documents.",
                            fontSize = 11.sp,
                            color = PlayBookColors.InkSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorMetaRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = PlayBookColors.InkSecondary,
            letterSpacing = 0.7.sp
        )
        Text(
            text = value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = PlayBookColors.InkPrimary,
            lineHeight = 15.sp
        )
    }
}
