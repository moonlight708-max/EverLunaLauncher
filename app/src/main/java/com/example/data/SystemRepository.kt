package com.example.data

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.model.AudioTrack
import com.example.model.DeviceFileItem
import com.example.model.FileSortField
import com.example.model.InstalledApp
import com.example.model.MimeCategory
import com.example.model.RecycleBinEntry
import com.example.model.StorageVolumeInfo
import com.example.model.SystemTelemetry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class SystemRepository(private val context: Context) {

    private val recycleStageDir: File by lazy {
        File(context.filesDir, "recycle_bin").apply { mkdirs() }
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun buildManageAllFilesIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } catch (_: Exception) {
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun getPrimaryStoragePath(): String = Environment.getExternalStorageDirectory().absolutePath

    fun getQuickAccessPaths(): List<Pair<String, String>> {
        val root = Environment.getExternalStorageDirectory()
        return listOf(
            "Downloads" to File(root, Environment.DIRECTORY_DOWNLOADS).absolutePath,
            "Documents" to File(root, Environment.DIRECTORY_DOCUMENTS).absolutePath,
            "Pictures" to File(root, Environment.DIRECTORY_PICTURES).absolutePath,
            "DCIM / Camera" to File(root, Environment.DIRECTORY_DCIM).absolutePath,
            "Movies" to File(root, Environment.DIRECTORY_MOVIES).absolutePath,
            "Music" to File(root, Environment.DIRECTORY_MUSIC).absolutePath
        )
    }

    fun getStorageVolumes(): List<StorageVolumeInfo> {
        val volumes = mutableListOf<StorageVolumeInfo>()
        val primary = Environment.getExternalStorageDirectory()
        volumes += buildVolumeInfo("Local Disk", "C:", primary)

        val externalDirs = context.getExternalFilesDirs(null)
        var driveChar = 'D'
        externalDirs.drop(1).forEach { dir ->
            if (dir != null) {
                val rootPath = dir.absolutePath.substringBefore("/Android/data")
                val rootFile = File(rootPath)
                if (rootFile.exists() && rootFile.absolutePath != primary.absolutePath) {
                    volumes += buildVolumeInfo("Removable Disk", "$driveChar:", rootFile)
                    driveChar++
                }
            }
        }
        return volumes
    }

    private fun buildVolumeInfo(name: String, driveLetter: String, dir: File): StorageVolumeInfo {
        return try {
            val stat = StatFs(dir.absolutePath)
            StorageVolumeInfo(
                name = name,
                driveLetter = driveLetter,
                rootPath = dir.absolutePath,
                totalBytes = stat.totalBytes,
                freeBytes = stat.availableBytes
            )
        } catch (_: Exception) {
            StorageVolumeInfo(name, driveLetter, dir.absolutePath, 0L, 0L)
        }
    }

    fun listFiles(
        dirPath: String,
        sortField: FileSortField = FileSortField.NAME,
        ascending: Boolean = true,
        showHidden: Boolean = false
    ): List<DeviceFileItem> {
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val children = dir.listFiles() ?: return emptyList()

        val items = children
            .filter { showHidden || !it.name.startsWith(".") }
            .map { file -> fileToDeviceItem(file) }

        val folders = items.filter { it.isDirectory }
        val files = items.filter { !it.isDirectory }

        val comparator = when (sortField) {
            FileSortField.NAME -> compareBy<DeviceFileItem> { it.name.lowercase(Locale.getDefault()) }
            FileSortField.DATE -> compareBy { it.lastModified }
            FileSortField.SIZE -> compareBy { it.sizeBytes }
            FileSortField.TYPE -> compareBy<DeviceFileItem> { it.mimeCategory.name }
                .thenBy { it.name.lowercase(Locale.getDefault()) }
        }

        val sortedFolders = if (ascending) folders.sortedWith(comparator) else folders.sortedWith(comparator.reversed())
        val sortedFiles = if (ascending) files.sortedWith(comparator) else files.sortedWith(comparator.reversed())
        return sortedFolders + sortedFiles
    }

    fun searchFiles(rootPath: String, query: String, maxResults: Int = 120): List<DeviceFileItem> {
        val trimmed = query.trim().lowercase(Locale.getDefault())
        if (trimmed.isEmpty()) return emptyList()
        val root = File(rootPath)
        if (!root.exists()) return emptyList()

        val results = mutableListOf<DeviceFileItem>()
        val queue = ArrayDeque<File>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && results.size < maxResults && visited < 4000) {
            val current = queue.removeFirst()
            visited++
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.name.lowercase(Locale.getDefault()).contains(trimmed)) {
                    results.add(fileToDeviceItem(child))
                    if (results.size >= maxResults) break
                }
                if (child.isDirectory && child.name != "Android") {
                    queue.add(child)
                }
            }
        }
        return results
    }

    fun getSiblingMediaFiles(filePath: String, category: MimeCategory): List<DeviceFileItem> {
        val file = File(filePath)
        val parent = file.parentFile ?: return emptyList()
        return listFiles(parent.absolutePath)
            .filter { !it.isDirectory && it.mimeCategory == category }
    }

    fun getRecentMediaFiles(limit: Int = 8): List<DeviceFileItem> {
        if (!hasAllFilesAccess()) return emptyList()
        val root = Environment.getExternalStorageDirectory()
        val candidateDirs = listOf(
            File(root, Environment.DIRECTORY_DOWNLOADS),
            File(root, Environment.DIRECTORY_PICTURES),
            File(root, Environment.DIRECTORY_DCIM + "/Camera"),
            File(root, Environment.DIRECTORY_MOVIES),
            File(root, Environment.DIRECTORY_DOCUMENTS)
        )
        val all = mutableListOf<DeviceFileItem>()
        candidateDirs.forEach { dir ->
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && !f.name.startsWith(".")) {
                        all.add(fileToDeviceItem(f))
                    }
                }
            }
        }
        return all.sortedByDescending { it.lastModified }.take(limit)
    }

    fun fileToDeviceItem(file: File): DeviceFileItem {
        val isDir = file.isDirectory
        val count = if (isDir) (file.list()?.size ?: 0) else 0
        return DeviceFileItem(
            name = file.name,
            path = file.absolutePath,
            isDirectory = isDir,
            sizeBytes = if (isDir) 0L else file.length(),
            lastModified = file.lastModified(),
            mimeCategory = if (isDir) MimeCategory.FOLDER else classifyExtension(file.extension),
            childCount = count
        )
    }

    fun classifyExtension(ext: String): MimeCategory {
        return when (ext.lowercase(Locale.getDefault())) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif" -> MimeCategory.IMAGE
            "mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v" -> MimeCategory.VIDEO
            "mp3", "wav", "flac", "aac", "ogg", "m4a" -> MimeCategory.AUDIO
            "txt", "md", "json", "xml", "log", "kt", "java", "py", "js", "ts", "html", "css", "csv", "ini", "yaml", "yml" -> MimeCategory.TEXT
            "apk" -> MimeCategory.APK
            "zip", "rar", "7z", "tar", "gz" -> MimeCategory.ARCHIVE
            else -> MimeCategory.OTHER
        }
    }

    fun createFolder(parentPath: String, name: String): Result<File> = runCatching {
        val clean = name.trim().ifEmpty { "New Folder" }
        var target = File(parentPath, clean)
        var idx = 2
        while (target.exists()) {
            target = File(parentPath, "$clean ($idx)")
            idx++
        }
        if (!target.mkdirs()) error("Could not create folder ${target.name}")
        target
    }

    fun createTextFile(parentPath: String, name: String, content: String = ""): Result<File> = runCatching {
        val clean = name.trim().ifEmpty { "New Text Document.txt" }
        var target = File(parentPath, clean)
        var idx = 2
        while (target.exists()) {
            val base = clean.substringBeforeLast(".")
            val ext = clean.substringAfterLast(".", "txt")
            target = File(parentPath, "$base ($idx).$ext")
            idx++
        }
        target.writeText(content)
        target
    }

    fun readTextFile(path: String, maxBytes: Int = 512 * 1024): Result<String> = runCatching {
        val file = File(path)
        if (!file.exists()) error("File not found")
        if (file.length() > maxBytes) {
            file.inputStream().use { input ->
                val buffer = ByteArray(maxBytes)
                val read = input.read(buffer)
                String(buffer, 0, read.coerceAtLeast(0)) + "\n\n... [Truncated preview for large file]"
            }
        } else {
            file.readText()
        }
    }

    fun writeTextFile(path: String, content: String): Result<Unit> = runCatching {
        val file = File(path)
        file.parentFile?.mkdirs()
        file.writeText(content)
    }

    fun renameFile(path: String, newName: String): Result<File> = runCatching {
        val src = File(path)
        val clean = newName.trim()
        if (clean.isEmpty()) error("Name cannot be empty")
        val dst = File(src.parentFile, clean)
        if (dst.exists()) error("An item named $clean already exists")
        if (!src.renameTo(dst)) error("Rename failed")
        dst
    }

    fun copyOrMove(paths: List<String>, targetDirPath: String, isCut: Boolean): Result<Int> = runCatching {
        val targetDir = File(targetDirPath)
        if (!targetDir.exists() || !targetDir.isDirectory) error("Target directory invalid")
        var count = 0
        paths.forEach { srcPath ->
            val src = File(srcPath)
            if (!src.exists()) return@forEach
            var dst = File(targetDir, src.name)
            if (dst.absolutePath == src.absolutePath) {
                if (isCut) return@forEach
                dst = File(targetDir, "${src.nameWithoutExtension} - Copy${if (src.extension.isNotEmpty()) ".${src.extension}" else ""}")
            }
            if (isCut) {
                if (!src.renameTo(dst)) {
                    src.copyRecursively(dst, overwrite = true)
                    src.deleteRecursively()
                }
            } else {
                src.copyRecursively(dst, overwrite = true)
            }
            count++
        }
        count
    }

    fun moveToRecycleBin(path: String): Result<RecycleBinEntry> = runCatching {
        val src = File(path)
        if (!src.exists()) error("File not found")
        val id = UUID.randomUUID().toString()
        val staged = File(recycleStageDir, "${id}_${src.name}")
        val size = if (src.isDirectory) 0L else src.length()
        if (!src.renameTo(staged)) {
            src.copyRecursively(staged, overwrite = true)
            src.deleteRecursively()
        }
        RecycleBinEntry(
            id = id,
            originalPath = src.absolutePath,
            stagedPath = staged.absolutePath,
            name = src.name,
            isDirectory = staged.isDirectory,
            deletedAt = System.currentTimeMillis(),
            sizeBytes = size
        )
    }

    fun restoreFromRecycleBin(entry: RecycleBinEntry): Result<Unit> = runCatching {
        val staged = File(entry.stagedPath)
        val dst = File(entry.originalPath)
        dst.parentFile?.mkdirs()
        if (!staged.renameTo(dst)) {
            staged.copyRecursively(dst, overwrite = true)
            staged.deleteRecursively()
        }
    }

    fun deletePermanently(path: String): Result<Unit> = runCatching {
        val target = File(path)
        if (target.exists() && !target.deleteRecursively()) {
            error("Could not delete ${target.name}")
        }
    }

    fun openFileExternally(path: String): Result<Unit> = runCatching {
        val file = File(path)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase(Locale.getDefault()))
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open with").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun importWallpaperToInternal(sourceUri: Uri, isVideo: Boolean): Result<String> = runCatching {
        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val ext = if (isVideo) "mp4" else "jpg"
        val target = File(dir, if (isVideo) "live_wallpaper.$ext" else "custom_wallpaper.$ext")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("Cannot read selected media")
        Uri.fromFile(target).toString()
    }

    fun loadDeviceAudioTracks(): List<AudioTrack> {
        val trackMap = linkedMapOf<String, AudioTrack>()

        // 1. Scan internal imported audio directory (works even before All-Files permission)
        val importedDir = File(context.filesDir, "music_imports")
        if (importedDir.exists() && importedDir.isDirectory) {
            importedDir.listFiles()?.forEach { file ->
                if (file.isFile && classifyExtension(file.extension) == MimeCategory.AUDIO) {
                    val track = buildAudioTrackFromFile(file)
                    trackMap[track.path] = track
                }
            }
        }

        // 2. Scan MediaStore & device folders when storage access is available
        if (hasAllFilesAccess()) {
            val projection = arrayOf(
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.IS_MUSIC
            )
            runCatching {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                    null,
                    "${MediaStore.Audio.Media.TITLE} ASC"
                )?.use { cursor ->
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    while (cursor.moveToNext()) {
                        val path = cursor.getString(dataCol) ?: continue
                        val f = File(path)
                        if (!f.exists() || !f.isFile) continue
                        val rawTitle = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: f.nameWithoutExtension
                        val rawArtist = cursor.getString(artistCol)
                        val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                        val dur = cursor.getLong(durCol).coerceAtLeast(0L)
                        val size = cursor.getLong(sizeCol).coerceAtLeast(f.length())
                        trackMap[path] = AudioTrack(
                            path = path,
                            title = rawTitle,
                            artist = artist,
                            durationMs = dur,
                            sizeBytes = size
                        )
                    }
                }
            }

            // Also scan user-imported audio folder
            val importedDir = File(context.filesDir, "music_imports")
            if (importedDir.exists() && importedDir.isDirectory) {
                importedDir.listFiles()?.forEach { file ->
                    if (file.isFile && classifyExtension(file.extension) == MimeCategory.AUDIO) {
                        val canon = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
                        if (!trackMap.containsKey(canon) && !trackMap.containsKey(file.absolutePath)) {
                            trackMap[file.absolutePath] = buildAudioTrackFromFile(file)
                        }
                    }
                }
            }

            // Fallback folder scan in Music / Download / Recordings / Audio
            val root = Environment.getExternalStorageDirectory()
            val scanDirs = listOf(
                File(root, Environment.DIRECTORY_MUSIC),
                File(root, Environment.DIRECTORY_DOWNLOADS),
                File(root, "Audio"),
                File(root, "Recordings")
            )
            scanDirs.forEach { dir ->
                if (dir.exists() && dir.isDirectory) {
                    dir.walkTopDown().maxDepth(3).forEach { file ->
                        if (file.isFile && !file.name.startsWith(".") && classifyExtension(file.extension) == MimeCategory.AUDIO) {
                            val canon = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
                            if (!trackMap.containsKey(canon) && !trackMap.containsKey(file.absolutePath)) {
                                trackMap[file.absolutePath] = buildAudioTrackFromFile(file)
                            }
                        }
                    }
                }
            }
        }

        val seenCanonical = HashSet<String>()
        val seenExactSignature = HashSet<String>()
        return trackMap.values
            .sortedBy { it.title.lowercase(Locale.getDefault()) }
            .filter { track ->
                val canon = runCatching { File(track.path).canonicalPath }.getOrDefault(track.path)
                val sig = "${track.title.lowercase(Locale.getDefault()).trim()}|${track.durationMs / 1000L}|${track.sizeBytes}"
                seenCanonical.add(canon) && seenExactSignature.add(sig)
            }
    }

    fun deleteImportedAudioCopyIfOwned(path: String) {
        runCatching {
            val importsRoot = File(context.filesDir, "music_imports").canonicalPath
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(importsRoot)) {
                file.delete()
            }
        }
    }

    fun buildAudioTrackFromFile(file: File): AudioTrack {
        var title = file.nameWithoutExtension
        var artist = "Unknown Artist"
        var duration = 0L
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                ?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.let { duration = it.coerceAtLeast(0L) }
        }
        runCatching { retriever.release() }
        return AudioTrack(
            path = file.absolutePath,
            title = title,
            artist = artist,
            durationMs = duration,
            sizeBytes = file.length()
        )
    }

    fun importAudioFromUri(sourceUri: Uri): Result<AudioTrack> = runCatching {
        val dir = File(context.filesDir, "music_imports").apply { mkdirs() }
        var displayName = "track_${System.currentTimeMillis()}.mp3"
        context.contentResolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
            }
        }
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._ -]"), "_")
        val target = File(dir, safeName)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Cannot open selected audio file")
        buildAudioTrackFromFile(target)
    }

    fun loadInstalledApps(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        return resolveInfos
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                InstalledApp(
                    packageName = info.activityInfo.packageName,
                    label = info.loadLabel(pm).toString(),
                    icon = runCatching { info.loadIcon(pm) }.getOrNull()
                )
            }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun launchAndroidApp(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            ?: return false
        context.startActivity(launchIntent)
        return true
    }

    fun openAndroidAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun uninstallAndroidApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAndroidSystemSettings() {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun openInChrome(url: String): Boolean {
        val targetUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://www.google.com"
        val chromeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            setPackage("com.android.chrome")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chromeIntent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                true
            }.getOrDefault(false)
        }
    }

    fun savePaintBitmap(bitmap: Bitmap, fileName: String): Result<String> = runCatching {
        val targetDir = if (hasAllFilesAccess()) {
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "EverLuna Paint")
        } else {
            File(context.filesDir, "paint_artworks")
        }
        targetDir.mkdirs()
        val safeName = if (fileName.endsWith(".png", ignoreCase = true)) fileName else "$fileName.png"
        val outFile = File(targetDir, safeName)
        outFile.outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        outFile.absolutePath
    }

    fun readTelemetry(): SystemTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val now = Date()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
        val dateFmt = SimpleDateFormat("MM/dd/yyyy", Locale.US)
        val dayFmt = SimpleDateFormat("EEEE", Locale.US)

        return SystemTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isWifiConnected = isWifi || hasInternet,
            wifiName = if (isWifi) "Wi-Fi Connected" else if (hasInternet) "Mobile Data" else "Offline",
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            cpuCores = Runtime.getRuntime().availableProcessors(),
            formattedTime = timeFmt.format(now),
            formattedDate = dateFmt.format(now),
            formattedDayOfWeek = dayFmt.format(now)
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }
}
