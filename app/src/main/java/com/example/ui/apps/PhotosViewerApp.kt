package com.example.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.data.SystemRepository
import com.example.model.DeviceFileItem
import com.example.model.MimeCategory
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.HydroSurfaceElevated
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PhotosViewerApp(
    repository: SystemRepository,
    initialFilePath: String?,
    hasStorageAccess: Boolean,
    onRequestStoragePermission: () -> Unit,
    onOpenThisPc: () -> Unit,
    onSetWallpaper: (String) -> Unit,
    onUpdateTitle: (String) -> Unit
) {
    var activePath by remember(initialFilePath) { mutableStateOf(initialFilePath) }
    var galleryImages by remember { mutableStateOf<List<DeviceFileItem>>(emptyList()) }
    var siblings by remember { mutableStateOf<List<DeviceFileItem>>(emptyList()) }
    var zoom by remember(activePath) { mutableFloatStateOf(1f) }
    var rotation by remember(activePath) { mutableFloatStateOf(0f) }

    LaunchedEffect(activePath, hasStorageAccess) {
        if (activePath != null) {
            onUpdateTitle("Hydro Photos — ${File(activePath!!).name}")
            siblings = withContext(Dispatchers.IO) {
                repository.getSiblingMediaFiles(activePath!!, MimeCategory.IMAGE)
            }
        } else {
            onUpdateTitle("Hydro Photos")
            if (hasStorageAccess) {
                galleryImages = withContext(Dispatchers.IO) {
                    val dirs = listOf(
                        File(repository.getPrimaryStoragePath(), "Pictures"),
                        File(repository.getPrimaryStoragePath(), "DCIM/Camera"),
                        File(repository.getPrimaryStoragePath(), "Download")
                    )
                    dirs.flatMap { d ->
                        if (d.exists() && d.isDirectory) {
                            repository.listFiles(d.absolutePath).filter { it.mimeCategory == MimeCategory.IMAGE }
                        } else emptyList()
                    }.sortedByDescending { it.lastModified }
                }
            }
        }
    }

    if (activePath == null) {
        // Gallery Picker Mode inside Hydro Photos
        Column(modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.6f))) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HydroGlassDark.copy(alpha = 0.8f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Phone Photo Gallery (${galleryImages.size})", style = MaterialTheme.typography.titleMedium, color = PneumaIce)
                }
                Button(
                    onClick = onOpenThisPc,
                    colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = HydroCyan)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Browse in This PC")
                }
            }

            if (!hasStorageAccess) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Storage permission needed to view all photos", color = TextSecondary)
                        Button(
                            onClick = onRequestStoragePermission,
                            colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight)
                        ) {
                            Text("Grant Storage Permission")
                        }
                    }
                }
            } else if (galleryImages.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No photos found in Pictures, Camera, or Download", color = TextMuted)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(116.dp),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(galleryImages, key = { it.path }) { img ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(HydroSurfaceElevated.copy(alpha = 0.5f))
                                .border(1.dp, HydroCardBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .clickable { activePath = img.path }
                                .padding(6.dp)
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(model = File(img.path)),
                                contentDescription = img.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(img.name, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        return
    }

    val currentIdx = siblings.indexOfFirst { it.path == activePath }
    val currentFile = File(activePath!!)

    Column(modifier = Modifier.fillMaxSize().background(AbyssalMidnight)) {
        // Top Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(FontaineNavy.copy(alpha = 0.9f))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { activePath = null }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Gallery", tint = HydroCyan, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = currentFile.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(200.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    enabled = currentIdx > 0,
                    onClick = { activePath = siblings[currentIdx - 1].path },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous", tint = if (currentIdx > 0) PneumaIce else TextMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    enabled = currentIdx in 0 until (siblings.size - 1),
                    onClick = { activePath = siblings[currentIdx + 1].path },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next", tint = if (currentIdx in 0 until (siblings.size - 1)) PneumaIce else TextMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.5f) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom Out", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
                Text("${(zoom * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = HydroCyan)
                IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(3.5f) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom In", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { rotation = (rotation + 90f) % 360f }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { zoom = 1f; rotation = 0f }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HydroSurfaceElevated)
                        .clickable { onSetWallpaper(currentFile.absolutePath) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Set Wallpaper", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }

        // Photo Canvas
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF030712))
                .padding(12.dp)
        ) {
            Image(
                painter = rememberAsyncImagePainter(model = currentFile),
                contentDescription = currentFile.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoom,
                        scaleY = zoom,
                        rotationZ = rotation
                    )
            )
        }

        // Bottom Info Strip
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(HydroGlassDark.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (siblings.isNotEmpty() && currentIdx >= 0) "${currentIdx + 1} of ${siblings.size} in folder" else currentFile.parent ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = repository.formatBytes(currentFile.length()),
                style = MaterialTheme.typography.labelSmall,
                color = HydroCyan
            )
        }
    }
}
