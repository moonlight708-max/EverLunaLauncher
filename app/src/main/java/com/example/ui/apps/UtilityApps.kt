package com.example.ui.apps

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.ButtonDefaults.buttonColors
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.SystemRepository
import com.example.model.PcWindow
import com.example.model.RecycleBinEntry
import com.example.model.SystemTelemetry
import com.example.ui.components.ChristmasColors
import com.example.ui.components.PcAppIconBadge
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroEmerald
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.HydroSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFamily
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

@Composable
fun NotepadApp(
    repository: SystemRepository,
    initialFilePath: String?,
    onShowToast: (String) -> Unit,
    onUpdateTitle: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var activePath by remember(initialFilePath) { mutableStateOf(initialFilePath) }
    var text by remember(initialFilePath) { mutableStateOf("") }
    var dirty by remember { mutableStateOf(false) }

    LaunchedEffect(activePath) {
        val path = activePath
        if (path != null) {
            onUpdateTitle("Notepad — ${File(path).name}")
            val loaded = withContext(Dispatchers.IO) { repository.readTextFile(path) }
            loaded.onSuccess {
                text = it
                dirty = false
            }.onFailure {
                onShowToast(it.message ?: "Unable to read file")
            }
        } else {
            onUpdateTitle("Notepad — Untitled.txt")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.72f))) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(HydroGlassDark.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = (activePath?.let { File(it).name } ?: "Untitled.txt") + if (dirty) " *" else "",
                style = MaterialTheme.typography.titleMedium,
                color = PneumaIce
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        activePath = null
                        text = ""
                        dirty = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = TextPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("New", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val targetPath = activePath ?: File(
                                repository.getPrimaryStoragePath(),
                                "Documents/FurinaNote_${System.currentTimeMillis()}.txt"
                            ).absolutePath
                            repository.writeTextFile(targetPath, text)
                                .onSuccess {
                                    withContext(Dispatchers.Main) {
                                        activePath = targetPath
                                        dirty = false
                                        onShowToast("Saved to ${File(targetPath).name}")
                                    }
                                }
                                .onFailure { err ->
                                    withContext(Dispatchers.Main) {
                                        onShowToast(err.message ?: "Save failed (grant storage permission)")
                                    }
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        BasicTextField(
            value = text,
            onValueChange = {
                text = it
                dirty = true
            },
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = TextPrimary
            ),
            cursorBrush = SolidColor(HydroCyan),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(14.dp),
            decorationBox = { inner ->
                if (text.isEmpty()) {
                    Text("Start typing notes, code, or logs...", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                }
                inner()
            }
        )

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(FontaineNavy.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text("${text.lines().size} lines • ${text.length} chars", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("UTF-8", style = MaterialTheme.typography.labelSmall, color = HydroCyan)
        }
    }
}

@Composable
fun CalculatorApp() {
    var display by remember { mutableStateOf("0") }
    var previousVal by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }
    var historyText by remember { mutableStateOf("") }

    fun formatNum(v: Double): String {
        return if (v % 1.0 == 0.0 && kotlin.math.abs(v) < 1e12) v.toLong().toString()
        else String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
    }

    fun applyPending(current: Double): Double {
        val prev = previousVal ?: return current
        return when (pendingOp) {
            "+" -> prev + current
            "-" -> prev - current
            "×" -> prev * current
            "÷" -> if (current != 0.0) prev / current else Double.NaN
            else -> current
        }
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                display = "0"; previousVal = null; pendingOp = null; resetNext = false; historyText = ""
            }
            "CE" -> {
                display = "0"; resetNext = false
            }
            "⌫" -> {
                display = if (display.length > 1) display.dropLast(1) else "0"
            }
            "+/-" -> {
                val v = display.toDoubleOrNull() ?: return
                display = formatNum(-v)
            }
            "%" -> {
                val v = display.toDoubleOrNull() ?: return
                display = formatNum(v / 100.0)
            }
            "+", "-", "×", "÷" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                val res = if (pendingOp != null && !resetNext) applyPending(cur) else cur
                previousVal = res
                pendingOp = key
                display = formatNum(res)
                historyText = "${formatNum(res)} $key"
                resetNext = true
            }
            "=" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                if (pendingOp != null && previousVal != null) {
                    val res = applyPending(cur)
                    historyText = "${formatNum(previousVal!!)} $pendingOp ${formatNum(cur)} ="
                    display = if (res.isNaN()) "Error" else formatNum(res)
                    previousVal = null
                    pendingOp = null
                    resetNext = true
                }
            }
            "." -> {
                if (resetNext) {
                    display = "0."; resetNext = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                display = if (resetNext || display == "0") {
                    resetNext = false
                    key
                } else {
                    (display + key).take(16)
                }
            }
        }
    }

    val rows = listOf(
        listOf("%", "CE", "C", "⌫"),
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("+/-", "0", ".", "+")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.8f)).padding(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(FontaineNavy)
                .border(1.dp, HydroCardBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Text(historyText, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            Spacer(modifier = Modifier.height(4.dp))
            Text(display, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = PneumaIce, maxLines = 1)
        }

        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                row.forEach { label ->
                    val isOp = label in listOf("÷", "×", "-", "+", "%", "CE", "C", "⌫")
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isOp) HydroSurfaceElevated else FontaineNavy.copy(alpha = 0.9f))
                            .border(1.dp, HydroCardBorder.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .clickable { onKey(label) }
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium, color = if (isOp) HydroCyan else TextPrimary)
                    }
                }
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(HydroCyan)
                .clickable { onKey("=") }
        ) {
            Text("=", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AbyssalMidnight)
        }
    }
}

@Composable
fun TerminalApp(
    repository: SystemRepository,
    telemetry: SystemTelemetry
) {
    val scope = rememberCoroutineScope()
    val lines = remember {
        mutableStateListOf(
            "EverLuna Launcher HydroShell [Version 1.0.2026]",
            "(c) Fontaine Hydro Desktop Environment. Type 'help' for commands.",
            ""
        )
    }
    var cwd by remember { mutableStateOf(repository.getPrimaryStoragePath()) }
    var command by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    fun executeCommand(raw: String) {
        val cmd = raw.trim()
        lines.add("PS $cwd> $cmd")
        if (cmd.isEmpty()) return

        val parts = cmd.split(Regex("\\s+"))
        val head = parts[0].lowercase(Locale.US)
        val arg = cmd.removePrefix(parts[0]).trim()

        when (head) {
            "help" -> {
                lines.addAll(
                    listOf(
                        "Built-in commands: help, clear, pwd, ls, cd <dir>, cat <file>, mkdir <name>, neofetch, uname, df, free",
                        "Any other standard Linux shell utility (e.g. id, date, echo, ps) runs directly on the device shell."
                    )
                )
            }
            "clear", "cls" -> lines.clear()
            "pwd" -> lines.add(cwd)
            "cd" -> {
                val target = when {
                    arg.isEmpty() -> repository.getPrimaryStoragePath()
                    arg == ".." -> File(cwd).parentFile?.absolutePath ?: cwd
                    arg.startsWith("/") -> arg
                    else -> File(cwd, arg).absolutePath
                }
                val f = File(target)
                if (f.exists() && f.isDirectory) cwd = f.canonicalPath
                else lines.add("cd: directory not found: $target")
            }
            "ls", "dir" -> {
                val dir = File(cwd)
                val entries = dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                if (entries == null) lines.add("Permission denied or unreadable directory.")
                else entries.take(80).forEach {
                    val tag = if (it.isDirectory) "<DIR>" else repository.formatBytes(it.length())
                    lines.add(String.format(Locale.US, "%-12s %s", tag, it.name))
                }
            }
            "cat" -> {
                val target = if (arg.startsWith("/")) arg else File(cwd, arg).absolutePath
                repository.readTextFile(target, 16 * 1024)
                    .onSuccess { content -> lines.addAll(content.lines().take(60)) }
                    .onFailure { lines.add("cat: ${it.message}") }
            }
            "mkdir" -> {
                repository.createFolder(cwd, arg)
                    .onSuccess { lines.add("Created folder: ${it.name}") }
                    .onFailure { lines.add("mkdir: ${it.message}") }
            }
            "neofetch" -> {
                lines.addAll(
                    listOf(
                        "   /\\     everluna@fontaine-pc",
                        "  /  \\    -------------------",
                        " / Hydro\\ OS: EverLuna Launcher (${telemetry.androidVersion})",
                        " \\  /\\  / Host: ${telemetry.deviceModel}",
                        "  \\/  \\/  CPU: ${telemetry.cpuCores} Cores | RAM: ${telemetry.availableRamMb}/${telemetry.totalRamMb} MB",
                        "          Shell: HydroShell 1.0"
                    )
                )
            }
            else -> {
                scope.launch(Dispatchers.IO) {
                    val output = runCatching {
                        val proc = ProcessBuilder("sh", "-c", cmd)
                            .directory(File(cwd).takeIf { it.exists() })
                            .redirectErrorStream(true)
                            .start()
                        val text = proc.inputStream.bufferedReader().readText()
                        proc.waitFor()
                        text
                    }.getOrElse { "Error: ${it.message}" }
                    withContext(Dispatchers.Main) {
                        output.lines().filter { it.isNotEmpty() }.take(80).forEach { lines.add(it) }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040812))
            .padding(10.dp)
    ) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(lines) { line ->
                Text(
                    text = line,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = if (line.startsWith("PS ")) HydroCyan else PneumaIce
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(FontaineNavy)
                .border(1.dp, HydroCardBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text("PS>", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = RoyalGold)
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = command,
                onValueChange = { command = it },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = TextPrimary),
                cursorBrush = SolidColor(HydroCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    executeCommand(command)
                    command = ""
                }),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (command.isEmpty()) Text("Enter command (e.g. neofetch, ls, help)...", color = TextMuted, fontSize = 12.sp)
                    inner()
                }
            )
            Text(
                text = "Run",
                style = MaterialTheme.typography.labelMedium,
                color = HydroCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        executeCommand(command)
                        command = ""
                    }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun TaskManagerApp(
    windows: List<PcWindow>,
    telemetry: SystemTelemetry,
    onFocusWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit
) {
    val usedRam = (telemetry.totalRamMb - telemetry.availableRamMb).coerceAtLeast(0L)
    val ramFrac = if (telemetry.totalRamMb > 0L) (usedRam.toFloat() / telemetry.totalRamMb).coerceIn(0f, 1f) else 0f

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.72f)).padding(14.dp)
    ) {
        // System Performance Cards
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HydroGlassDark)
                    .border(1.dp, HydroCardBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text("Memory (RAM)", style = MaterialTheme.typography.labelMedium, color = HydroCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Text("$usedRam MB / ${telemetry.totalRamMb} MB", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { ramFrac },
                    color = HydroCyan,
                    trackColor = AbyssalMidnight,
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HydroGlassDark)
                    .border(1.dp, HydroCardBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text("CPU & Power", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${telemetry.cpuCores} Cores • ${telemetry.batteryPercent}% Battery", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(telemetry.deviceModel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }

        Text("Running PC Windows (${windows.size})", style = MaterialTheme.typography.titleMedium, color = PneumaIce)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(windows, key = { it.id }) { win ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(HydroSurfaceElevated.copy(alpha = 0.6f))
                        .clickable { onFocusWindow(win.id) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    PcAppIconBadge(appType = win.appType, size = 26.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(win.title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${win.desktopId.label} • ${if (win.isMinimized) "Minimized" else "Active"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Button(
                        onClick = { onCloseWindow(win.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = WindowCloseRed.copy(alpha = 0.25f), contentColor = WindowCloseRed),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("End Task", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserApp(
    onOpenInExternalChrome: (String) -> Unit = {}
) {
    var urlInput by remember { mutableStateOf("") }
    var currentLoadedUrl by remember { mutableStateOf("chrome://newtab") }
    var isHomeTab by remember { mutableStateOf(true) }
    var desktopMode by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(100) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            }
        }
    }

    fun loadUrl(raw: String) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty() || cleaned == "chrome://newtab") {
            isHomeTab = true
            pageError = null
            urlInput = ""
            currentLoadedUrl = "chrome://newtab"
            return
        }
        val url = when {
            cleaned.startsWith("http://") || cleaned.startsWith("https://") -> cleaned
            cleaned.contains(".") && !cleaned.contains(" ") -> "https://$cleaned"
            else -> "https://www.google.com/search?q=${android.net.Uri.encode(cleaned)}"
        }
        isHomeTab = false
        pageError = null
        urlInput = url
        currentLoadedUrl = url
        webViewRef?.loadUrl(url)
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A1B1E))) {
        // Christmas Frosted Chrome Top Tab Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF061618), Color(0xFF112C29), Color(0xFF280B15))
                    )
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF153B37), Color(0xFF3E111E))
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(ChristmasColors.SnowWhite.copy(alpha = 0.65f), ChristmasColors.StarGold.copy(alpha = 0.72f))
                        ),
                        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                com.example.ui.components.ChromeEmblemIcon(size = 16.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isHomeTab) "Noel Tab — Chrome" else currentLoadedUrl.removePrefix("https://").removePrefix("http://").take(28),
                    style = MaterialTheme.typography.labelMedium,
                    color = ChristmasColors.SnowWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChristmasColors.SantaCrimson.copy(alpha = 0.28f))
                    .border(1.dp, ChristmasColors.StarGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .clickable {
                        onOpenInExternalChrome(if (isHomeTab) "https://www.google.com" else currentLoadedUrl)
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open Chrome App", tint = ChristmasColors.StarGold, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Open Real Chrome", style = MaterialTheme.typography.labelSmall, color = ChristmasColors.CandleGold)
            }
        }

        // Christmas Omnibox Navigation Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF11292B))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = {
                    val wv = webViewRef
                    if (wv != null && wv.canGoBack() && !isHomeTab) {
                        wv.goBack()
                    } else {
                        isHomeTab = true
                        urlInput = ""
                        pageError = null
                    }
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFFE8EAED), modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { webViewRef?.goForward() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = Color(0xFFE8EAED), modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    if (isHomeTab) loadUrl("https://www.google.com") else {
                        pageError = null
                        webViewRef?.reload()
                    }
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = Color(0xFF8AB4F8), modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = { loadUrl("chrome://newtab") },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Rounded.Home, contentDescription = "Home", tint = Color(0xFFE8EAED), modifier = Modifier.size(16.dp))
            }

            // Omnibox URL input
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF202124))
                    .border(1.dp, Color(0xFF3C4043), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF9AA0A6), modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(6.dp))
                BasicTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFE8EAED)),
                    cursorBrush = SolidColor(Color(0xFF8AB4F8)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { loadUrl(urlInput) }),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (urlInput.isEmpty()) {
                            Text("Search Google or type a URL", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9AA0A6))
                        }
                        inner()
                    }
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (desktopMode) Color(0xFF8AB4F8).copy(alpha = 0.2f) else Color(0xFF35363A))
                    .border(1.dp, if (desktopMode) Color(0xFF8AB4F8) else Color(0xFF5F6368), RoundedCornerShape(8.dp))
                    .clickable {
                        desktopMode = !desktopMode
                        webViewRef?.settings?.userAgentString = if (desktopMode) {
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                        } else null
                        if (!isHomeTab) webViewRef?.reload()
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = if (desktopMode) Color(0xFF8AB4F8) else Color(0xFF9AA0A6), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (desktopMode) "PC Site" else "Mobile", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE8EAED))
                }
            }
        }

        // Chrome Bookmarks Strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF292A2D))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            listOf(
                "Google" to "https://www.google.com",
                "YouTube" to "https://www.youtube.com",
                "GitHub" to "https://github.com",
                "Wikipedia" to "https://en.wikipedia.org",
                "Translator" to "https://translate.google.com"
            ).forEach { (name, link) ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE8EAED),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF35363A))
                        .clickable { loadUrl(link) }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (!isHomeTab && progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = Color(0xFF8AB4F8),
                trackColor = Color(0xFF202124),
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        }

        // Content Area: Chrome New Tab Page OR Live Software-Backed WebView (fixes black WebView screen inside scaled Compose window)
        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.White)) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.WHITE)
                        // Use software layer to avoid blank/black WebView surface inside virtual-scaled clipped Compose windows
                        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.userAgentString =
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (url != null && url != "about:blank") {
                                    urlInput = url
                                    currentLoadedUrl = url
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    pageError = error?.description?.toString() ?: "Unable to connect to page"
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                    }
                },
                update = { webViewRef = it },
                modifier = Modifier.fillMaxSize()
            )

            if (isHomeTab) {
                ChromeNewTabScreen(
                    onSearchOrUrl = { loadUrl(it) },
                    onOpenExternalChrome = { onOpenInExternalChrome("https://www.google.com") }
                )
            } else if (pageError != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize().background(Color(0xFF202124)).padding(24.dp)
                ) {
                    com.example.ui.components.ChromeEmblemIcon(size = 44.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Page could not be loaded in embedded view", style = MaterialTheme.typography.titleMedium, color = Color(0xFFE8EAED))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(pageError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF9AA0A6))
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { loadUrl(currentLoadedUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8AB4F8), contentColor = Color(0xFF202124))
                        ) { Text("Retry") }
                        Button(
                            onClick = { onOpenInExternalChrome(currentLoadedUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF35363A), contentColor = Color(0xFFE8EAED))
                        ) { Text("Open in Real Chrome") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChromeNewTabScreen(
    onSearchOrUrl: (String) -> Unit,
    onOpenExternalChrome: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF202124))
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            com.example.ui.components.ChromeEmblemIcon(size = 40.dp)
            Text("Google Chrome", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFFE8EAED))
        }
        Spacer(modifier = Modifier.height(18.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .width(440.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(Color(0xFF303134))
                .border(1.dp, Color(0xFF5F6368), RoundedCornerShape(21.dp))
                .padding(horizontal = 16.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF9AA0A6), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFFE8EAED)),
                cursorBrush = SolidColor(Color(0xFF8AB4F8)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (query.isNotBlank()) onSearchOrUrl(query)
                }),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text("Search Google or type a URL...", color = Color(0xFF9AA0A6), style = MaterialTheme.typography.bodyMedium)
                    }
                    inner()
                }
            )
            if (query.isNotBlank()) {
                Text(
                    text = "Go",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF8AB4F8),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSearchOrUrl(query) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(
                Triple("Google", "G", Color(0xFF4285F4)) to "https://www.google.com",
                Triple("YouTube", "YT", Color(0xFFEA4335)) to "https://www.youtube.com",
                Triple("GitHub", "GH", Color(0xFF9AA0A6)) to "https://github.com",
                Triple("Wikipedia", "W", Color(0xFF34A853)) to "https://en.wikipedia.org"
            ).forEach { (meta, url) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(74.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSearchOrUrl(url) }
                        .padding(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(meta.third.copy(alpha = 0.2f))
                            .border(1.dp, meta.third.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Text(meta.second, fontWeight = FontWeight.Bold, color = meta.third)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(meta.first, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE8EAED), maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onOpenExternalChrome,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303134), contentColor = Color(0xFF8AB4F8))
        ) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Launch Full Android Chrome")
        }
    }
}

@Composable
fun RecycleBinApp(
    entries: List<RecycleBinEntry>,
    repository: SystemRepository,
    onRestore: (RecycleBinEntry) -> Unit,
    onDeletePermanently: (RecycleBinEntry) -> Unit,
    onEmptyAll: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.7f))) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(HydroGlassDark.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text("Recycle Bin (${entries.size})", style = MaterialTheme.typography.titleMedium, color = PneumaIce)
            if (entries.isNotEmpty()) {
                Button(
                    onClick = onEmptyAll,
                    colors = ButtonDefaults.buttonColors(containerColor = WindowCloseRed.copy(alpha = 0.25f), contentColor = WindowCloseRed),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Empty Recycle Bin", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Recycle Bin is empty", color = TextSecondary)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(entries, key = { it.id }) { entry ->
                    val dateStr = remember(entry.deletedAt) {
                        SimpleDateFormat("MM/dd HH:mm", Locale.US).format(Date(entry.deletedAt))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(HydroSurfaceElevated.copy(alpha = 0.6f))
                            .padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Deleted $dateStr • ${repository.formatBytes(entry.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        IconButton(onClick = { onRestore(entry) }) {
                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = HydroEmerald)
                        }
                        IconButton(onClick = { onDeletePermanently(entry) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Delete permanently", tint = WindowCloseRed)
                        }
                    }
                }
            }
        }
    }
}
