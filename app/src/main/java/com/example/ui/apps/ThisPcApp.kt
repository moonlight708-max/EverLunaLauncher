package com.example.ui.apps

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.data.SystemRepository
import com.example.model.ClipboardFileOp
import com.example.model.DeviceFileItem
import com.example.model.FileSortField
import com.example.model.MimeCategory
import com.example.model.StorageVolumeInfo
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroAmber
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroEmerald
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.HydroSurfaceElevated
import com.example.ui.theme.OusiaIndigo
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WindowCloseRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val THIS_PC_HOME = "__THIS_PC__"

@Composable
fun ThisPcApp(
    repository: SystemRepository,
    hasStorageAccess: Boolean,
    storageVolumes: List<StorageVolumeInfo>,
    clipboard: ClipboardFileOp?,
    onRequestStoragePermission: () -> Unit,
    onOpenFile: (DeviceFileItem) -> Unit,
    onSetClipboard: (List<String>, Boolean) -> Unit,
    onClearClipboard: () -> Unit,
    onMoveToRecycleBin: (String, () -> Unit) -> Unit,
    onSetWallpaperFromFile: (String) -> Unit,
    onSetVideoWallpaper: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val backStack = remember { mutableStateListOf<String>() }
    val forwardStack = remember { mutableStateListOf<String>() }
    var currentPath by remember { mutableStateOf(THIS_PC_HOME) }
    var files by remember { mutableStateOf<List<DeviceFileItem>>(emptyList()) }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var isGridView by remember { mutableStateOf(true) }
    var sortField by remember { mutableStateOf(FileSortField.NAME) }
    var sortAsc by remember { mutableStateOf(true) }
    var showHidden by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableStateOf(0) }

    // Dialog states
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DeviceFileItem?>(null) }
    var propertiesTarget by remember { mutableStateOf<DeviceFileItem?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    fun navigateTo(path: String, pushHistory: Boolean = true) {
        if (path == currentPath) return
        if (pushHistory) {
            backStack.add(currentPath)
            forwardStack.clear()
        }
        currentPath = path
        selectedPath = null
        searchQuery = ""
        isSearching = false
    }

    LaunchedEffect(currentPath, hasStorageAccess, sortField, sortAsc, showHidden, searchQuery, refreshTrigger) {
        if (!hasStorageAccess || currentPath == THIS_PC_HOME) {
            files = emptyList()
            return@LaunchedEffect
        }
        files = withContext(Dispatchers.IO) {
            if (searchQuery.isNotBlank()) {
                repository.searchFiles(currentPath, searchQuery)
            } else {
                repository.listFiles(currentPath, sortField, sortAsc, showHidden)
            }
        }
    }

    val quickAccess = remember { repository.getQuickAccessPaths() }

    Column(modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.55f))) {
        // Top Explorer Navigation & Address Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(HydroGlassDark.copy(alpha = 0.7f))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(
                enabled = backStack.isNotEmpty(),
                onClick = {
                    val prev = backStack.removeAt(backStack.lastIndex)
                    forwardStack.add(currentPath)
                    currentPath = prev
                    selectedPath = null
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = if (backStack.isNotEmpty()) TextPrimary else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                enabled = forwardStack.isNotEmpty(),
                onClick = {
                    val next = forwardStack.removeAt(forwardStack.lastIndex)
                    backStack.add(currentPath)
                    currentPath = next
                    selectedPath = null
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Forward",
                    tint = if (forwardStack.isNotEmpty()) TextPrimary else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                enabled = currentPath != THIS_PC_HOME,
                onClick = {
                    val primary = repository.getPrimaryStoragePath()
                    if (currentPath == primary) {
                        navigateTo(THIS_PC_HOME)
                    } else {
                        val parent = File(currentPath).parentFile?.absolutePath ?: THIS_PC_HOME
                        navigateTo(if (parent.length < primary.length) THIS_PC_HOME else parent)
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Rounded.ArrowUpward,
                    contentDescription = "Up",
                    tint = if (currentPath != THIS_PC_HOME) TextPrimary else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = { refreshTrigger++ },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = HydroCyan, modifier = Modifier.size(16.dp))
            }

            // Breadcrumb Address Box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AbyssalMidnight.copy(alpha = 0.75f))
                    .border(1.dp, HydroCardBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp)
            ) {
                Icon(Icons.Rounded.Computer, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "This PC",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (currentPath == THIS_PC_HOME) HydroCyan else TextSecondary,
                    modifier = Modifier.clickable { navigateTo(THIS_PC_HOME) }
                )
                if (currentPath != THIS_PC_HOME) {
                    val primary = repository.getPrimaryStoragePath()
                    val rel = currentPath.removePrefix(primary).trim('/')
                    Text("  >  ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = "Local Disk (C:)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (rel.isEmpty()) HydroCyan else TextSecondary,
                        modifier = Modifier.clickable { navigateTo(primary) }
                    )
                    if (rel.isNotEmpty()) {
                        var acc = primary
                        rel.split('/').forEach { segment ->
                            acc = "$acc/$segment"
                            val targetAcc = acc
                            Text("  >  ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = segment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (targetAcc == currentPath) HydroCyan else TextSecondary,
                                modifier = Modifier.clickable { navigateTo(targetAcc) }
                            )
                        }
                    }
                }
            }

            // Folder Search Box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .width(175.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AbyssalMidnight.copy(alpha = 0.75f))
                    .border(1.dp, HydroCardBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        isSearching = it.isNotBlank()
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    cursorBrush = SolidColor(HydroCyan),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text("Search folder", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        }
                        inner()
                    }
                )
            }
        }

        // Command Bar (New, Cut, Copy, Paste, Rename, Delete, Sort, View)
        if (hasStorageAccess && currentPath != THIS_PC_HOME) {
            val selectedItem = files.firstOrNull { it.path == selectedPath }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FontaineNavy.copy(alpha = 0.8f))
                    .border(width = 1.dp, color = HydroCardBorder.copy(alpha = 0.25f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                CommandActionPill(Icons.Rounded.CreateNewFolder, "New Folder", HydroCyan) { showNewFolderDialog = true }
                CommandActionPill(Icons.Rounded.NoteAdd, "New File", PneumaIce) { showNewFileDialog = true }

                if (selectedItem != null) {
                    CommandActionPill(Icons.Rounded.ContentCut, "Cut", PneumaIce) {
                        onSetClipboard(listOf(selectedItem.path), true)
                    }
                    CommandActionPill(Icons.Rounded.ContentCopy, "Copy", PneumaIce) {
                        onSetClipboard(listOf(selectedItem.path), false)
                    }
                    CommandActionPill(Icons.Rounded.DriveFileRenameOutline, "Rename", RoyalGold) {
                        renameTarget = selectedItem
                    }
                    CommandActionPill(Icons.Rounded.Delete, "Delete", WindowCloseRed) {
                        onMoveToRecycleBin(selectedItem.path) { refreshTrigger++ }
                        selectedPath = null
                    }
                }

                if (clipboard != null && clipboard.paths.isNotEmpty()) {
                    CommandActionPill(Icons.Rounded.ContentPaste, "Paste (${clipboard.paths.size})", HydroEmerald) {
                        scope.launch(Dispatchers.IO) {
                            repository.copyOrMove(clipboard.paths, currentPath, clipboard.isCut)
                                .onSuccess { count ->
                                    withContext(Dispatchers.Main) {
                                        onShowToast("Pasted $count item(s)")
                                        if (clipboard.isCut) onClearClipboard()
                                        refreshTrigger++
                                    }
                                }
                                .onFailure { err ->
                                    withContext(Dispatchers.Main) { onShowToast(err.message ?: "Paste failed") }
                                }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box {
                    CommandActionPill(Icons.Rounded.Sort, "Sort: ${sortField.label}", TextSecondary) {
                        showSortMenu = true
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        FileSortField.entries.forEach { field ->
                            DropdownMenuItem(
                                text = { Text("${field.label} ${if (sortField == field) (if (sortAsc) "↑" else "↓") else ""}") },
                                onClick = {
                                    if (sortField == field) sortAsc = !sortAsc else sortField = field
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                CommandActionPill(
                    icon = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    label = if (isGridView) "Details" else "Grid",
                    tint = TextSecondary
                ) { isGridView = !isGridView }

                CommandActionPill(
                    icon = if (showHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    label = if (showHidden) "Hidden On" else "Hidden Off",
                    tint = if (showHidden) HydroCyan else TextMuted
                ) { showHidden = !showHidden }
            }
        }

        // Body: Left Navigation Pane + Main File Area
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Left Sidebar
            LazyColumn(
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .width(175.dp)
                    .fillMaxHeight()
                    .background(AbyssalMidnight.copy(alpha = 0.45f))
                    .border(width = 1.dp, color = HydroCardBorder.copy(alpha = 0.25f))
            ) {
                item {
                    Text(
                        "Quick access",
                        style = MaterialTheme.typography.labelMedium,
                        color = HydroCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                items(quickAccess) { (label, path) ->
                    SidebarNavItem(
                        icon = Icons.Rounded.Folder,
                        label = label,
                        selected = currentPath == path,
                        tint = RoyalGold,
                        onClick = { if (hasStorageAccess) navigateTo(path) else onRequestStoragePermission() }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "This PC",
                        style = MaterialTheme.typography.labelMedium,
                        color = HydroCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                item {
                    SidebarNavItem(
                        icon = Icons.Rounded.Computer,
                        label = "This PC",
                        selected = currentPath == THIS_PC_HOME,
                        tint = HydroCyan,
                        onClick = { navigateTo(THIS_PC_HOME) }
                    )
                }
                items(storageVolumes) { vol ->
                    SidebarNavItem(
                        icon = Icons.Rounded.Storage,
                        label = "${vol.name} (${vol.driveLetter})",
                        selected = currentPath == vol.rootPath,
                        tint = PneumaIce,
                        onClick = { if (hasStorageAccess) navigateTo(vol.rootPath) else onRequestStoragePermission() }
                    )
                }
            }

            // Main Explorer Content Area
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (!hasStorageAccess) {
                    StoragePermissionGate(
                        onGrantClick = onRequestStoragePermission,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (currentPath == THIS_PC_HOME) {
                    ThisPcHomeView(
                        repository = repository,
                        quickAccess = quickAccess,
                        volumes = storageVolumes,
                        onOpenPath = { navigateTo(it) }
                    )
                } else if (files.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isSearching) "No files match \"$searchQuery\"" else "This folder is empty",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(112.dp),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(files, key = { it.path }) { item ->
                            FileGridCard(
                                item = item,
                                selected = selectedPath == item.path,
                                onSelect = { selectedPath = item.path },
                                onOpen = {
                                    if (item.isDirectory) navigateTo(item.path) else onOpenFile(item)
                                },
                                onOpenExternal = {
                                    repository.openFileExternally(item.path)
                                        .onFailure { onShowToast("No app can open ${item.name}") }
                                },
                                onCopy = { onSetClipboard(listOf(item.path), false) },
                                onCut = { onSetClipboard(listOf(item.path), true) },
                                onRename = { renameTarget = item },
                                onDelete = { onMoveToRecycleBin(item.path) { refreshTrigger++ } },
                                onSetWallpaper = { onSetWallpaperFromFile(item.path) },
                                onSetVideoWallpaper = { onSetVideoWallpaper(item.path) },
                                onProperties = { propertiesTarget = item }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(files, key = { it.path }) { item ->
                            FileDetailRow(
                                item = item,
                                repository = repository,
                                selected = selectedPath == item.path,
                                onSelect = { selectedPath = item.path },
                                onOpen = {
                                    if (item.isDirectory) navigateTo(item.path) else onOpenFile(item)
                                },
                                onOpenExternal = {
                                    repository.openFileExternally(item.path)
                                        .onFailure { onShowToast("No app can open ${item.name}") }
                                },
                                onCopy = { onSetClipboard(listOf(item.path), false) },
                                onCut = { onSetClipboard(listOf(item.path), true) },
                                onRename = { renameTarget = item },
                                onDelete = { onMoveToRecycleBin(item.path) { refreshTrigger++ } },
                                onSetWallpaper = { onSetWallpaperFromFile(item.path) },
                                onSetVideoWallpaper = { onSetVideoWallpaper(item.path) },
                                onProperties = { propertiesTarget = item }
                            )
                        }
                    }
                }
            }
        }

        // Status Bar
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(HydroGlassDark.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (!hasStorageAccess) "Storage permission required"
                else if (currentPath == THIS_PC_HOME) "${storageVolumes.size} drive(s) • ${quickAccess.size} quick folders"
                else "${files.size} item(s)",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = if (currentPath == THIS_PC_HOME) "This PC" else currentPath,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    // New Folder Dialog
    if (showNewFolderDialog) {
        InputNameDialog(
            title = "Create New Folder",
            initialValue = "New Folder",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                scope.launch(Dispatchers.IO) {
                    repository.createFolder(currentPath, name)
                        .onSuccess {
                            withContext(Dispatchers.Main) {
                                refreshTrigger++
                                showNewFolderDialog = false
                            }
                        }
                        .onFailure { err ->
                            withContext(Dispatchers.Main) { onShowToast(err.message ?: "Failed") }
                        }
                }
            }
        )
    }

    // New File Dialog
    if (showNewFileDialog) {
        InputNameDialog(
            title = "Create New Text Document",
            initialValue = "New Note.txt",
            confirmLabel = "Create",
            onDismiss = { showNewFileDialog = false },
            onConfirm = { name ->
                scope.launch(Dispatchers.IO) {
                    repository.createTextFile(currentPath, name)
                        .onSuccess {
                            withContext(Dispatchers.Main) {
                                refreshTrigger++
                                showNewFileDialog = false
                            }
                        }
                        .onFailure { err ->
                            withContext(Dispatchers.Main) { onShowToast(err.message ?: "Failed") }
                        }
                }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        InputNameDialog(
            title = "Rename \"${target.name}\"",
            initialValue = target.name,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                scope.launch(Dispatchers.IO) {
                    repository.renameFile(target.path, newName)
                        .onSuccess {
                            withContext(Dispatchers.Main) {
                                refreshTrigger++
                                renameTarget = null
                            }
                        }
                        .onFailure { err ->
                            withContext(Dispatchers.Main) { onShowToast(err.message ?: "Rename failed") }
                        }
                }
            }
        )
    }

    // Properties Dialog
    propertiesTarget?.let { target ->
        val dateStr = remember(target.lastModified) {
            SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date(target.lastModified))
        }
        AlertDialog(
            onDismissRequest = { propertiesTarget = null },
            title = { Text("${target.name} Properties", color = PneumaIce) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Type: ${if (target.isDirectory) "File Folder" else target.mimeCategory.name}", color = TextPrimary)
                    Text("Location: ${target.path}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (target.isDirectory) "Items: ${target.childCount}" else "Size: ${repository.formatBytes(target.sizeBytes)}",
                        color = TextPrimary
                    )
                    Text("Modified: $dateStr", color = TextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { propertiesTarget = null }) {
                    Text("OK", color = HydroCyan)
                }
            },
            containerColor = FontaineNavy
        )
    }
}

@Composable
private fun StoragePermissionGate(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .width(420.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(HydroGlassDark.copy(alpha = 0.9f))
            .border(1.2.dp, HydroCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(24.dp)
    ) {
        Icon(Icons.Rounded.Security, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(44.dp))
        Text(
            text = "Grant All-Files Access for This PC",
            style = MaterialTheme.typography.titleLarge,
            color = PneumaIce,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Allow full storage access so This PC can browse all folders, photos, videos, downloads, and documents on your phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onGrantClick,
            colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight),
            modifier = Modifier.testTag("grant_storage_permission_button")
        ) {
            Text("Grant Storage Permission", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ThisPcHomeView(
    repository: SystemRepository,
    quickAccess: List<Pair<String, String>>,
    volumes: List<StorageVolumeInfo>,
    onOpenPath: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Folders", style = MaterialTheme.typography.titleMedium, color = PneumaIce)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickAccess.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { (name, path) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HydroSurfaceElevated.copy(alpha = 0.72f))
                                    .border(1.dp, HydroCardBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable { onOpenPath(path) }
                                    .padding(12.dp)
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }

        item {
            Text("Devices and drives", style = MaterialTheme.typography.titleMedium, color = PneumaIce)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                volumes.forEach { vol ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(HydroSurfaceElevated.copy(alpha = 0.8f))
                            .border(1.dp, HydroCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable { onOpenPath(vol.rootPath) }
                            .padding(14.dp)
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${vol.name} (${vol.driveLetter})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { vol.usedFraction },
                                color = if (vol.usedFraction > 0.88f) WindowCloseRed else HydroCyan,
                                trackColor = AbyssalMidnight,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${repository.formatBytes(vol.freeBytes)} free of ${repository.formatBytes(vol.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileGridCard(
    item: DeviceFileItem,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onOpenExternal: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onSetWallpaper: () -> Unit,
    onSetVideoWallpaper: () -> Unit,
    onProperties: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) HydroCyan.copy(alpha = 0.22f) else HydroSurfaceElevated.copy(alpha = 0.45f)
            )
            .border(
                width = 1.dp,
                color = if (selected) HydroCyan else HydroCardBorder.copy(alpha = 0.3f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable {
                if (selected) onOpen() else onSelect()
            }
            .padding(8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                if (item.mimeCategory == MimeCategory.IMAGE) {
                    Image(
                        painter = rememberAsyncImagePainter(model = File(item.path)),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    FileMimeIcon(item = item, size = 40.dp)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "File options",
                tint = TextSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { menuExpanded = true }
            )
            FileItemActionMenu(
                expanded = menuExpanded,
                item = item,
                onDismiss = { menuExpanded = false },
                onOpen = onOpen,
                onOpenExternal = onOpenExternal,
                onCopy = onCopy,
                onCut = onCut,
                onRename = onRename,
                onDelete = onDelete,
                onSetWallpaper = onSetWallpaper,
                onSetVideoWallpaper = onSetVideoWallpaper,
                onProperties = onProperties
            )
        }
    }
}

@Composable
private fun FileDetailRow(
    item: DeviceFileItem,
    repository: SystemRepository,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onOpenExternal: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onSetWallpaper: () -> Unit,
    onSetVideoWallpaper: () -> Unit,
    onProperties: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateStr = remember(item.lastModified) {
        SimpleDateFormat("MM/dd/yy HH:mm", Locale.US).format(Date(item.lastModified))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) HydroCyan.copy(alpha = 0.22f) else HydroSurfaceElevated.copy(alpha = 0.35f))
            .border(1.dp, if (selected) HydroCyan else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable { if (selected) onOpen() else onSelect() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        FileMimeIcon(item = item, size = 24.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(item.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(dateStr, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(96.dp))
        Text(
            text = if (item.isDirectory) "${item.childCount} items" else repository.formatBytes(item.sizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            textAlign = TextAlign.End,
            modifier = Modifier.width(72.dp)
        )
        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
            FileItemActionMenu(
                expanded = menuExpanded,
                item = item,
                onDismiss = { menuExpanded = false },
                onOpen = onOpen,
                onOpenExternal = onOpenExternal,
                onCopy = onCopy,
                onCut = onCut,
                onRename = onRename,
                onDelete = onDelete,
                onSetWallpaper = onSetWallpaper,
                onSetVideoWallpaper = onSetVideoWallpaper,
                onProperties = onProperties
            )
        }
    }
}

@Composable
private fun FileItemActionMenu(
    expanded: Boolean,
    item: DeviceFileItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onOpenExternal: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onSetWallpaper: () -> Unit,
    onSetVideoWallpaper: () -> Unit,
    onProperties: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Open") }, onClick = { onDismiss(); onOpen() })
        if (!item.isDirectory) {
            DropdownMenuItem(text = { Text("Open with Android App") }, onClick = { onDismiss(); onOpenExternal() })
        }
        if (item.mimeCategory == MimeCategory.IMAGE) {
            DropdownMenuItem(text = { Text("Set as Wallpaper") }, onClick = { onDismiss(); onSetWallpaper() })
        }
        if (item.mimeCategory == MimeCategory.VIDEO) {
            DropdownMenuItem(text = { Text("Set as Live Wallpaper") }, onClick = { onDismiss(); onSetVideoWallpaper() })
        }
        DropdownMenuItem(text = { Text("Copy") }, onClick = { onDismiss(); onCopy() })
        DropdownMenuItem(text = { Text("Cut") }, onClick = { onDismiss(); onCut() })
        DropdownMenuItem(text = { Text("Rename") }, onClick = { onDismiss(); onRename() })
        DropdownMenuItem(text = { Text("Delete") }, onClick = { onDismiss(); onDelete() })
        DropdownMenuItem(text = { Text("Properties") }, onClick = { onDismiss(); onProperties() })
    }
}

@Composable
private fun FileMimeIcon(item: DeviceFileItem, size: androidx.compose.ui.unit.Dp) {
    val (icon, tint) = when (item.mimeCategory) {
        MimeCategory.FOLDER -> Icons.Rounded.Folder to RoyalGold
        MimeCategory.IMAGE -> Icons.Rounded.Image to HydroCyan
        MimeCategory.VIDEO -> Icons.Rounded.VideoFile to OusiaIndigo
        MimeCategory.AUDIO -> Icons.Rounded.AudioFile to HydroEmerald
        MimeCategory.TEXT -> Icons.Rounded.Description to PneumaIce
        MimeCategory.APK -> Icons.Rounded.Android to HydroEmerald
        MimeCategory.ARCHIVE -> Icons.Rounded.FolderZip to HydroAmber
        MimeCategory.OTHER -> Icons.Rounded.InsertDriveFile to TextSecondary
    }
    Icon(icon, contentDescription = item.name, tint = tint, modifier = Modifier.size(size))
}

@Composable
private fun SidebarNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) HydroCyan.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = if (selected) PneumaIce else TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CommandActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(HydroSurfaceElevated.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

@Composable
private fun InputNameDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = PneumaIce) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) {
                Text(confirmLabel, color = HydroCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = FontaineNavy
    )
}
