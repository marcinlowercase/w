package marcinlowercase.w

import android.app.Activity
import android.content.ClipData
import androidx.compose.runtime.DisposableEffect
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.ViewTreeObserver
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import marcinlowercase.w.data.KeyboardPreferences
import marcinlowercase.w.data.SystemFontStyle
import marcinlowercase.w.model.DefaultLayout
import marcinlowercase.w.model.KeyDefinition
import marcinlowercase.w.model.KeyType
import marcinlowercase.w.model.KeyboardLayoutConfig
import marcinlowercase.w.model.KeyboardRow
import marcinlowercase.w.model.KeyboardThemeMode
import marcinlowercase.w.model.SecondaryBindings
import marcinlowercase.w.model.ThemeSettings
import marcinlowercase.w.ui.theme.WTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WTheme {
                var currentScreen by remember { mutableStateOf("settings") }

                when (currentScreen) {
                    "key_mapping" -> {
                        BackHandler { currentScreen = "settings" }
                        KeyMappingScreen(onNavigateBack = { currentScreen = "settings" })
                    }
                    "theme_settings" -> {
                        BackHandler { currentScreen = "settings" }
                        ThemeSettingsScreen(onNavigateBack = { currentScreen = "settings" })
                    }
                    else -> {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            topBar = { SettingsTopBar() }
                        ) { innerPadding ->
                            SettingsScreen(
                                modifier = Modifier.padding(innerPadding),
                                onNavigateToMapping = { currentScreen = "key_mapping" },
                                onNavigateToTheme = { currentScreen = "theme_settings" }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar() {
    TopAppBar(
        title = {
            Text(
                text = "the keyboard of oo1 studio",
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onNavigateToMapping: () -> Unit,
    onNavigateToTheme: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val preferences = remember { KeyboardPreferences(context) }
    val bottomPaddingState = preferences.bottomPaddingDp.collectAsState(initial = 24)
    val portraitKeyHeightState = preferences.portraitKeyHeightDp.collectAsState(initial = 53)
    val landscapeKeyHeightState = preferences.landscapeKeyHeightDp.collectAsState(initial = 38)
    val highlightColorState = preferences.highlightColorLong.collectAsState(initial = 0xFF001FFFL)
    val customFontPathState = preferences.customFontPath.collectAsState(initial = null)
    val customFontNameState = preferences.customFontName.collectAsState(initial = null)
    val systemFontStyleState = preferences.systemFontStyle.collectAsState(initial = SystemFontStyle.MONOSPACE)
    val soundEnabledState = preferences.soundEnabled.collectAsState(initial = true)
    val outsyncEnabledState = preferences.outsyncEnabled.collectAsState(initial = true)
    val themeModeState = preferences.themeMode.collectAsState(initial = KeyboardThemeMode.SYSTEM)
    val perAppThemesState = preferences.perAppThemes.collectAsState(initial = emptyMap())
    val settingsShortcutState = preferences.settingsShortcut.collectAsState(initial = "[ctrl][alt][shift],")
    val languageShortcutState = preferences.languageSwitchShortcut.collectAsState(initial = "[ctrl][shift]q")
    val launcherShortcutState = preferences.launcherShortcut.collectAsState(initial = "[ctrl][shift]a")
    val onboardingCompletedState = preferences.onboardingCompleted.collectAsState(initial = null)
    var settingsShortcutInput by remember(settingsShortcutState.value) { mutableStateOf(settingsShortcutState.value) }
    var shortcutInput by remember(languageShortcutState.value) { mutableStateOf(languageShortcutState.value) }
    var launcherShortcutInput by remember(launcherShortcutState.value) { mutableStateOf(launcherShortcutState.value) }
    var browserInstalled by remember { mutableStateOf(isBrowserInstalled(context)) }
    var isImeEnabled by remember { mutableStateOf(isKeyboardEnabled(context)) }
    var isImeActive by remember { mutableStateOf(isKeyboardActive(context)) }
    var showOnboardingManually by remember { mutableStateOf(false) }
    var testInputText by remember { mutableStateOf("") }
    val view = LocalView.current

    fun refreshSystemStates() {
        browserInstalled = isBrowserInstalled(context)
        isImeEnabled = isKeyboardEnabled(context)
        isImeActive = isKeyboardActive(context)
    }

    DisposableEffect(context, view) {
        val lifecycleOwner = context as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSystemStates()
            }
        }
        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) {
                refreshSystemStates()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            if (view.viewTreeObserver.isAlive) {
                view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            }
        }
    }

    val showOnboarding = showOnboardingManually || (onboardingCompletedState.value == false)
    if (showOnboarding) {
        OnboardingDialog(
            context = context,
            accentColor = Color(highlightColorState.value),
            isImeEnabled = isImeEnabled,
            isImeActive = isImeActive,
            onDismiss = {
                showOnboardingManually = false
                coroutineScope.launch {
                    preferences.setOnboardingCompleted(true)
                }
            }
        )
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    val fontFile = File(context.filesDir, "custom_keyboard_font.ttf")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        fontFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    val fileName = getFileNameFromUri(context, uri)
                    preferences.setCustomFont(fontFile.absolutePath, fileName)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        StatusCard(
            context = context,
            isImeEnabled = isImeEnabled,
            isImeActive = isImeActive,
            onOpenSetupGuide = { showOnboardingManually = true }
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "key mapping",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "customize secondary options, directional flicks, and custom symbols for every keycap.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                FilledTonalButton(
                    onClick = onNavigateToMapping,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("configure key bindings")
                }
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "sound on keypress",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "play native system audio clicks when tapping keys.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = soundEnabledState.value,
                    onCheckedChange = { isChecked ->
                        coroutineScope.launch {
                            preferences.setSoundEnabled(isChecked)
                        }
                    }
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "outsync",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (browserInstalled) {
                            "sync theme, padding, and highlight color dynamically when using the keyboard with \"the browser of oo1 studio\"."
                        } else {
                            "download \"the browser of oo1 studio\" to enable \"outsync\"."
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = browserInstalled && outsyncEnabledState.value,
                    enabled = browserInstalled,
                    onCheckedChange = { isChecked ->
                        coroutineScope.launch {
                            preferences.setOutsyncEnabled(isChecked)
                        }
                    }
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "theme settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val appOverrideCount = perAppThemesState.value.size
                val summarySuffix = if (appOverrideCount > 0) " · $appOverrideCount app custom" else ""
                Text(
                    text = "global: ${themeModeState.value.label.lowercase()}$summarySuffix. configure theme mode, highlight color, round corners, and per-app themes.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                FilledTonalButton(
                    onClick = onNavigateToTheme,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("configure theme settings")
                }
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "settings shortcut",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "keyboard shortcut to open the settings screen (default: [ctrl][alt][shift],).",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = settingsShortcutInput,
                    onValueChange = { newVal ->
                        settingsShortcutInput = newVal
                        coroutineScope.launch {
                            preferences.setSettingsShortcut(newVal.ifBlank { "[ctrl][alt][shift]," })
                        }
                    },
                    placeholder = { Text("[ctrl][alt][shift],") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "language switch shortcut",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "keyboard shortcut to cycle languages (default: [ctrl][shift]q). supports combinations like [ctrl][shift]q, [ctrl][space], or [alt][shift]z.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = shortcutInput,
                    onValueChange = { newVal ->
                        shortcutInput = newVal
                        coroutineScope.launch {
                            preferences.setLanguageSwitchShortcut(newVal.ifBlank { "[ctrl][shift]q" })
                        }
                    },
                    placeholder = { Text("[ctrl][shift]q") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "launcher mode shortcut",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "keyboard shortcut to toggle app launcher mode (default: [ctrl][shift]a).",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = launcherShortcutInput,
                    onValueChange = { newVal ->
                        launcherShortcutInput = newVal
                        coroutineScope.launch {
                            preferences.setLauncherShortcut(newVal.ifBlank { "[ctrl][shift]a" })
                        }
                    },
                    placeholder = { Text("[ctrl][shift]a") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "keyboard font",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "choose a system font or import any TTF or OTF font file (like JetBrains Mono, Fira Code, or Hack) to use on all keycaps.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val activeAccent = Color(highlightColorState.value)
                val onAccent = if (activeAccent.luminance() > 0.5f) Color.Black else Color.White

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SystemFontStyle.entries.forEach { style ->
                        val isSelected = customFontNameState.value == null && systemFontStyleState.value == style
                        val bgColor = if (isSelected) activeAccent else MaterialTheme.colorScheme.surfaceVariant
                        val textColor = if (isSelected) onAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        val previewFamily = when (style) {
                            SystemFontStyle.MONOSPACE -> FontFamily.Monospace
                            SystemFontStyle.SANS -> FontFamily.SansSerif
                            SystemFontStyle.SERIF -> FontFamily.Serif
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .clickable {
                                    coroutineScope.launch {
                                        val fontFile = File(context.filesDir, "custom_keyboard_font.ttf")
                                        if (fontFile.exists()) fontFile.delete()
                                        preferences.setSystemFontStyle(style)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = style.label,
                                color = textColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = previewFamily
                            )
                        }
                    }
                }

                val customFontPath = customFontPathState.value
                val customFontModified = customFontPath?.let { File(it).lastModified() } ?: 0L
                val customFontFamily = remember(customFontPath, customFontNameState.value, customFontModified) {
                    if (customFontPath.isNullOrEmpty()) {
                        null
                    } else {
                        val file = File(customFontPath)
                        if (file.exists() && file.canRead()) {
                            try {
                                FontFamily(Font(file))
                            } catch (_: Exception) {
                                null
                            }
                        } else {
                            null
                        }
                    }
                }
                val currentFontLabel = customFontNameState.value ?: when (systemFontStyleState.value) {
                    SystemFontStyle.MONOSPACE -> "system monospace"
                    SystemFontStyle.SANS -> "system sans"
                    SystemFontStyle.SERIF -> "system serif"
                }
                val currentFontFamily = when {
                    customFontFamily != null -> customFontFamily
                    customFontNameState.value != null -> FontFamily.Default
                    systemFontStyleState.value == SystemFontStyle.MONOSPACE -> FontFamily.Monospace
                    systemFontStyleState.value == SystemFontStyle.SANS -> FontFamily.SansSerif
                    else -> FontFamily.Serif
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "current font:",
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = currentFontLabel,
                        fontWeight = FontWeight.Bold,
                        fontFamily = currentFontFamily,
                        color = activeAccent
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "*/*"
                            }
                            fontPickerLauncher.launch(Intent.createChooser(intent, "select font file"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("import font")
                    }

                    if (customFontNameState.value != null) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    val fontFile = File(context.filesDir, "custom_keyboard_font.ttf")
                                    if (fontFile.exists()) fontFile.delete()
                                    preferences.setCustomFont(null, null)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("reset")
                        }
                    }
                }
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "layout & padding",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "adjust the bottom chin space to accommodate your device's screen size or navigation mode.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "bottom chin padding",
                        fontWeight = FontWeight.Medium
                    )
                    val highlightColorState = preferences.highlightColorLong.collectAsState(initial = 0xFF001FFF)
                    val activeAccent = Color(highlightColorState.value)
                    Text(
                        text = "${bottomPaddingState.value} dp",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = activeAccent
                    )
                }

                Slider(
                    value = bottomPaddingState.value.toFloat(),
                    onValueChange = { newValue ->
                        coroutineScope.launch {
                            preferences.setBottomPaddingDp(newValue.toInt())
                        }
                    },
                    valueRange = 0f..64f,
                    steps = 31
                )

                val activeHeightAccent = Color(highlightColorState.value)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "portrait key height",
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${portraitKeyHeightState.value} dp",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = activeHeightAccent
                    )
                }

                Slider(
                    value = portraitKeyHeightState.value.toFloat(),
                    onValueChange = { newValue ->
                        coroutineScope.launch {
                            preferences.setPortraitKeyHeightDp(newValue.toInt())
                        }
                    },
                    valueRange = 36f..72f,
                    steps = 35
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "landscape key height",
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${landscapeKeyHeightState.value} dp",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = activeHeightAccent
                    )
                }

                Slider(
                    value = landscapeKeyHeightState.value.toFloat(),
                    onValueChange = { newValue ->
                        coroutineScope.launch {
                            preferences.setLandscapeKeyHeightDp(newValue.toInt())
                        }
                    },
                    valueRange = 28f..60f,
                    steps = 31
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "test input",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = testInputText,
                    onValueChange = { testInputText = it },
                    placeholder = { Text("tap here to test padding and input") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}

fun getFileNameFromUri(context: Context, uri: Uri): String {
    val rawName = if (uri.scheme == "content") {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        val name = cursor.getString(index)
                        if (!name.isNullOrBlank()) return@runCatching name
                    }
                }
                null
            }
        }.getOrNull()
    } else {
        null
    } ?: uri.lastPathSegment?.substringAfterLast('/')

    return rawName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
        ?: rawName?.takeIf { it.isNotBlank() }
        ?: "custom font"
}

fun isBrowserInstalled(context: Context): Boolean {
    val packages = listOf("studio.oo1.browser", "marcinlowercase.a")
    return packages.any { pkg ->
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}

fun isKeyboardEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}

fun isKeyboardActive(context: Context): Boolean {
    val defaultIme = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    )
    return defaultIme?.startsWith("${context.packageName}/") == true
}

fun openSystemImeSettings(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val imId = imm.inputMethodList.find { it.packageName == context.packageName }?.id
        ?: "${context.packageName}/marcinlowercase.w.KeyboardImeService"
    val fragmentArgsKey = ":settings:fragment_args_key"
    val showFragmentArgsKey = ":settings:show_fragment_args"
    val args = Bundle().apply {
        putString(fragmentArgsKey, imId)
    }
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
        putExtra(fragmentArgsKey, imId)
        putExtra(showFragmentArgsKey, args)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    }
}

fun openInputLanguagesSettings(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val imId = imm.enabledInputMethodList.find { it.packageName == context.packageName }?.id
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SUBTYPE_SETTINGS).apply {
        if (imId != null) {
            putExtra(Settings.EXTRA_INPUT_METHOD_ID, imId)
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    }
}

@Composable
fun OnboardingDialog(
    context: Context,
    accentColor: Color,
    isImeEnabled: Boolean,
    isImeActive: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "keyboard setup guide",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "follow these steps to enable and switch to this keyboard on Android:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "step 1: enable keyboard",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isImeEnabled) "enabled" else "required",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isImeEnabled) accentColor else MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            text = "open system settings and toggle on \"${context.getString(R.string.app_name)}\".",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isImeEnabled) {
                            OutlinedButton(
                                onClick = { openSystemImeSettings(context) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("system settings")
                            }
                        } else {
                            Button(
                                onClick = { openSystemImeSettings(context) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("open system settings")
                            }
                        }
                    }
                }

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "step 2: switch keyboard",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when {
                                    isImeActive -> "active"
                                    isImeEnabled -> "ready"
                                    else -> "waiting"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isImeActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "tap switch active and select \"${context.getString(R.string.app_name)}\" from the list.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showInputMethodPicker()
                            },
                            enabled = isImeEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("switch active")
                        }
                    }
                }

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "step 3 (optional): add languages",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "to add Vietnamese (Telex or VNI), open input languages, turn off \"use system languages\", and toggle on the layouts you want.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { openInputLanguagesSettings(context) },
                            enabled = isImeEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("input languages")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isImeEnabled && isImeActive) {
                        Button(onClick = onDismiss) {
                            Text("done")
                        }
                    } else {
                        TextButton(onClick = onDismiss) {
                            Text("skip")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusCard(
    context: Context,
    isImeEnabled: Boolean,
    isImeActive: Boolean,
    onOpenSetupGuide: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "keyboard status",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            isImeActive -> "active"
                            isImeEnabled -> "enabled, not active"
                            else -> "not enabled"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenSetupGuide) {
                    Text("setup guide")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { openSystemImeSettings(context) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("system settings")
                }
                OutlinedButton(
                    onClick = { openInputLanguagesSettings(context) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("input languages")
                }
            }

            Button(
                onClick = {
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showInputMethodPicker()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("switch active")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyMappingScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val preferences = remember { KeyboardPreferences(context) }

    val appContext = context.applicationContext
    val focusManager = LocalFocusManager.current
    val savedJson by preferences.layoutConfigJson.collectAsState(initial = null)
    var layoutConfig by remember { mutableStateOf(DefaultLayout.create(context)) }
    var selectedKeyId by remember { mutableStateOf("c") }
    var availableSpaceLanguages by remember { mutableStateOf(getAvailableSpaceLanguages(context)) }
    var hasLoadedInitialConfig by remember { mutableStateOf(false) }
    var lastSavedJson by remember { mutableStateOf<String?>(null) }
    var latestPendingConfig by remember { mutableStateOf<KeyboardLayoutConfig?>(null) }
    var pendingSaveJob by remember { mutableStateOf<Job?>(null) }

    fun flushPendingSave() {
        val pending = latestPendingConfig ?: return
        pendingSaveJob?.cancel()
        pendingSaveJob = null
        latestPendingConfig = null
        val encoded = Json.encodeToString(pending)
        lastSavedJson = encoded
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            KeyboardPreferences(appContext).setLayoutConfigJson(encoded)
        }
    }

    DisposableEffect(context) {
        val lifecycleOwner = context as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                availableSpaceLanguages = getAvailableSpaceLanguages(context)
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                flushPendingSave()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            flushPendingSave()
        }
    }

    LaunchedEffect(savedJson) {
        if (pendingSaveJob?.isActive == true || latestPendingConfig != null) {
            return@LaunchedEffect
        }
        val currentJson = savedJson
        if (hasLoadedInitialConfig && currentJson == lastSavedJson) {
            return@LaunchedEffect
        }
        hasLoadedInitialConfig = true
        if (!currentJson.isNullOrEmpty()) {
            runCatching {
                val decoded = withContext(Dispatchers.Default) {
                    Json.decodeFromString<KeyboardLayoutConfig>(currentJson)
                }
                layoutConfig = decoded
            }
        } else {
            layoutConfig = DefaultLayout.create(context)
        }
    }

    val highlightColorState = preferences.highlightColorLong.collectAsState(initial = 0xFF001FFF)
    val activeAccent = Color(highlightColorState.value)

    val selectedKey = remember(layoutConfig, selectedKeyId) {
        layoutConfig.rows.flatMap { it.keys }.find { it.id == selectedKeyId }
    }

    fun saveConfig(updated: KeyboardLayoutConfig) {
        layoutConfig = updated
        latestPendingConfig = updated
        pendingSaveJob?.cancel()
        pendingSaveJob = coroutineScope.launch {
            delay(250L)
            val encoded = withContext(Dispatchers.Default) {
                Json.encodeToString(updated)
            }
            lastSavedJson = encoded
            latestPendingConfig = null
            preferences.setLayoutConfigJson(encoded)
        }
    }

    fun saveConfigImmediate(updated: KeyboardLayoutConfig) {
        pendingSaveJob?.cancel()
        pendingSaveJob = null
        latestPendingConfig = null
        layoutConfig = updated
        coroutineScope.launch {
            val encoded = withContext(Dispatchers.Default) {
                Json.encodeToString(updated)
            }
            lastSavedJson = encoded
            preferences.setLayoutConfigJson(encoded)
        }
    }

    fun updateKey(keyId: String, transform: (KeyDefinition) -> KeyDefinition) {
        val updatedRows = layoutConfig.rows.map { row ->
            KeyboardRow(
                keys = row.keys.map { key ->
                    if (key.id == keyId) transform(key) else key
                }
            )
        }
        saveConfig(layoutConfig.copy(rows = updatedRows))
    }

    fun updateSelectedKey(transform: (KeyDefinition) -> KeyDefinition) {
        updateKey(selectedKeyId, transform)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    val jsonText = Json { prettyPrint = true }.encodeToString(layoutConfig)
                    stream.write(jsonText.toByteArray())
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val text = stream.bufferedReader().readText()
                    val parsed = Json { ignoreUnknownKeys = true }.decodeFromString<KeyboardLayoutConfig>(text)
                    saveConfigImmediate(parsed)
                }
            }
        }
    }

    var pendingSvgTarget by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val clipboardManager = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }

    val svgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val svgText = stream.bufferedReader().readText()
                    clipboardManager.setPrimaryClip(ClipData.newPlainText("svg_code", svgText))
                    pendingSvgTarget?.invoke(svgText)
                }
            }
        }
    }

    fun pickSvg(onLoaded: (String) -> Unit) {
        pendingSvgTarget = onLoaded
        svgPickerLauncher.launch(arrayOf("image/svg+xml", "image/*", "text/*", "*/*"))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("key mapping", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = {
                        flushPendingSave()
                        onNavigateBack()
                    }) {
                        Text("back")
                    }
                },
                actions = {
                    TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }) {
                        Text("import")
                    }
                    TextButton(onClick = { exportLauncher.launch("w_keyboard_backup.json") }) {
                        Text("export")
                    }
                    TextButton(onClick = {
                        pendingSaveJob?.cancel()
                        pendingSaveJob = null
                        latestPendingConfig = null
                        lastSavedJson = null
                        layoutConfig = DefaultLayout.create(context)
                        coroutineScope.launch {
                            preferences.clearLayoutConfigJson()
                        }
                    }) {
                        Text("reset")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                    })
                }
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "select a keycap above to customize its bindings:",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    layoutConfig.rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            row.keys.forEach { key ->
                                if (key.type == KeyType.SPACER) {
                                    Spacer(modifier = Modifier.weight(key.weight))
                                } else {
                                    val isSelectable = key.type != KeyType.SPACER
                                    val isCharacterKey = key.type == KeyType.CHARACTER
                                    val isSelected = isSelectable && key.id == selectedKeyId
                                    val onAccent = if (activeAccent.luminance() > 0.5f) Color.Black else Color.White
                                    val keyBg = when {
                                        isSelected -> activeAccent
                                        isCharacterKey -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    }
                                    val textColor = when {
                                        isSelected -> onAccent
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(key.weight)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(keyBg)
                                            .border(
                                                if (isSelected) 1.5.dp else 0.5.dp,
                                                if (isSelected) Color.White else MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .clickable(enabled = isSelectable) {
                                                focusManager.clearFocus()
                                                selectedKeyId = key.id
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val previewText = key.displayLabel ?: key.primaryChar
                                        if (marcinlowercase.w.ui.isSvgOrPath(previewText)) {
                                            marcinlowercase.w.ui.SvgPathIcon(
                                                raw = previewText,
                                                tint = textColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = previewText,
                                                color = textColor,
                                                fontSize = 14.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            key(selectedKeyId) {
            if (selectedKey != null && selectedKey.type != KeyType.CHARACTER && selectedKey.type != KeyType.SPACER) {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "editing: ${selectedKey.id}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "payload is locked for modification keys. customize display text or SVG below.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        when (selectedKey.type) {
                            KeyType.SHIFT -> {
                                ModifierDisplayField(
                                    label = "shift disable",
                                    value = selectedKey.displayLabel ?: "",
                                    placeholder = "text or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(displayLabel = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(displayLabel = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                                ModifierDisplayField(
                                    label = "shift enable",
                                    value = selectedKey.shiftOnDisplay ?: "",
                                    placeholder = "text or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(shiftOnDisplay = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(shiftOnDisplay = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                                ModifierDisplayField(
                                    label = "caps lock",
                                    value = selectedKey.capsLockDisplay ?: "",
                                    placeholder = "text or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(capsLockDisplay = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(capsLockDisplay = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                                ModifierDisplayField(
                                    label = "tab (hold shift)",
                                    value = selectedKey.tabDisplay ?: "",
                                    placeholder = "tab or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(tabDisplay = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(tabDisplay = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                                ModifierDisplayField(
                                    label = "escape (hold shift)",
                                    value = selectedKey.escDisplay ?: "",
                                    placeholder = "esc or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(escDisplay = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(escDisplay = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                            }
                            KeyType.BACKSPACE -> {
                                ModifierDisplayField(
                                    label = "backspace",
                                    value = selectedKey.displayLabel ?: "",
                                    placeholder = "text or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(displayLabel = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(displayLabel = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                                ModifierDisplayField(
                                    label = "delete",
                                    value = selectedKey.deleteDisplay ?: "",
                                    placeholder = "text or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(deleteDisplay = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(deleteDisplay = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                            }
                            KeyType.MODIFIER -> {
                                val modLabel = when (selectedKey.id) {
                                    "ctrl" -> "control display / SVG"
                                    "alt" -> "alt display / SVG"
                                    else -> "display / SVG"
                                }
                                ModifierDisplayField(
                                    label = modLabel,
                                    value = selectedKey.displayLabel ?: "",
                                    placeholder = "${selectedKey.id} or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(displayLabel = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(displayLabel = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                            }
                            KeyType.SPACE -> {
                                availableSpaceLanguages.forEach { (langKey, langLabel) ->
                                    val currentVal = selectedKey.languageDisplays[langKey]
                                        ?: (if (langKey == "en") selectedKey.displayLabel else null)
                                        ?: ""
                                    ModifierDisplayField(
                                        label = "$langLabel display / SVG",
                                        value = currentVal,
                                        placeholder = "$langKey or SVG",
                                        onValueChange = { v ->
                                            updateSelectedKey { key ->
                                                val updatedMap = key.languageDisplays.toMutableMap()
                                                if (v.isEmpty()) {
                                                    updatedMap.remove(langKey)
                                                } else {
                                                    updatedMap[langKey] = v
                                                }
                                                val updatedDisplay = if (langKey == "en") v.ifEmpty { null } else key.displayLabel
                                                key.copy(
                                                    displayLabel = updatedDisplay,
                                                    languageDisplays = updatedMap
                                                )
                                            }
                                        },
                                        onPickSvg = {
                                            pickSvg { svg ->
                                                updateSelectedKey { key ->
                                                    val updatedMap = key.languageDisplays.toMutableMap()
                                                    if (svg.isEmpty()) {
                                                        updatedMap.remove(langKey)
                                                    } else {
                                                        updatedMap[langKey] = svg
                                                    }
                                                    val updatedDisplay = if (langKey == "en") svg.ifEmpty { null } else key.displayLabel
                                                    key.copy(
                                                        displayLabel = updatedDisplay,
                                                        languageDisplays = updatedMap
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            KeyType.ENTER -> {
                                ModifierDisplayField(
                                    label = "enter display / SVG",
                                    value = selectedKey.displayLabel ?: "",
                                    placeholder = "text or SVG",
                                    onValueChange = { v ->
                                        updateSelectedKey { it.copy(displayLabel = v.ifEmpty { null }) }
                                    },
                                    onPickSvg = {
                                        pickSvg { svg ->
                                            updateSelectedKey { it.copy(displayLabel = svg.ifEmpty { null }) }
                                        }
                                    }
                                )
                            }
                            else -> {}
                        }
                    }
                }
            } else if (selectedKey != null && selectedKey.type == KeyType.CHARACTER) {
                val sec = selectedKey.secondaries ?: SecondaryBindings()
                val isFirstColumn = selectedKey.id in listOf("1", "q", "a")
                val isLastColumn = selectedKey.id in listOf("0", "p", "l")

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "editing: '${selectedKey.primaryChar}'",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        OutlinedTextField(
                            value = selectedKey.primaryChar,
                            onValueChange = { newChar ->
                                updateSelectedKey { it.copy(primaryChar = newChar) }
                            },
                            label = { Text("primary key / macro payload") },
                            placeholder = { Text("e.g. 'c', '[ctrl]c', or '[ctrl]a[ctrl]c'") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        val isPrimaryDisplayEnabled = selectedKey.primaryChar.isNotEmpty() || !selectedKey.displayLabel.isNullOrEmpty()
                        ModifierDisplayField(
                            label = "keycap display label (optional)",
                            value = selectedKey.displayLabel ?: "",
                            placeholder = "e.g. 'COPY' or SVG",
                            enabled = isPrimaryDisplayEnabled,
                            onValueChange = { newLabel ->
                                updateSelectedKey { it.copy(displayLabel = newLabel.ifEmpty { null }) }
                            },
                            onPickSvg = {
                                pickSvg { svgText ->
                                    updateSelectedKey { it.copy(displayLabel = svgText.ifEmpty { null }) }
                                }
                            }
                        )

                        val isNumberKey = selectedKey.primaryChar.isNotEmpty() && selectedKey.primaryChar.all { it.isDigit() }
                        if (isNumberKey) {
                            OutlinedTextField(
                                value = selectedKey.shiftPrimaryChar ?: "",
                                onValueChange = { newShiftChar ->
                                    updateSelectedKey { it.copy(shiftPrimaryChar = newShiftChar.ifEmpty { null }) }
                                },
                                label = { Text("shift primary key / macro payload (optional)") },
                                placeholder = { Text("e.g. '#' or '[ctrl]c'") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            val isShiftDisplayEnabled = !selectedKey.shiftPrimaryChar.isNullOrEmpty() || !selectedKey.shiftDisplayLabel.isNullOrEmpty()
                            ModifierDisplayField(
                                label = "shift keycap display label (optional)",
                                value = selectedKey.shiftDisplayLabel ?: "",
                                placeholder = "e.g. '#' or SVG",
                                enabled = isShiftDisplayEnabled,
                                onValueChange = { newShiftLabel ->
                                    updateSelectedKey { it.copy(shiftDisplayLabel = newShiftLabel.ifEmpty { null }) }
                                },
                                onPickSvg = {
                                    pickSvg { svgText ->
                                        updateSelectedKey { it.copy(shiftDisplayLabel = svgText.ifEmpty { null }) }
                                    }
                                }
                            )
                        }

                        HorizontalDivider()

                        Text(
                            text = "directional secondaries (plus pattern)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        val currentKeyId = selectedKey.id

                        SecondaryDirectionEditor(
                            title = "center (default hold / corner hint)",
                            contentValue = sec.center ?: if (selectedKey.secondaries == null) (selectedKey.hint ?: "") else "",
                            onContentChange = { newContent ->
                                val cleaned = newContent.ifEmpty { null }
                                val displayCleaned = sec.centerDisplay?.ifEmpty { null }
                                val hintText = displayCleaned ?: cleaned
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(
                                        hint = hintText,
                                        secondaries = currentSec.copy(center = cleaned)
                                    )
                                }
                            },
                            displayValue = sec.centerDisplay ?: "",
                            onDisplayChange = { newDisplay ->
                                val cleanedDisplay = newDisplay.ifEmpty { null }
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    val hintText = cleanedDisplay ?: currentSec.center
                                    it.copy(
                                        hint = hintText,
                                        secondaries = currentSec.copy(centerDisplay = cleanedDisplay)
                                    )
                                }
                            },
                            onPickSvg = {
                                pickSvg { svgText ->
                                    val cleanedDisplay = svgText.ifEmpty { null }
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        val hintText = cleanedDisplay ?: currentSec.center
                                        it.copy(
                                            hint = hintText,
                                            secondaries = currentSec.copy(centerDisplay = cleanedDisplay)
                                        )
                                    }
                                }
                            },
                            onClearDisplay = {
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(
                                        hint = currentSec.center,
                                        secondaries = currentSec.copy(centerDisplay = null)
                                    )
                                }
                            }
                        )

                        SecondaryDirectionEditor(
                            title = "swipe up",
                            contentValue = sec.top ?: "",
                            onContentChange = { newTop ->
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(secondaries = currentSec.copy(top = newTop.ifEmpty { null }))
                                }
                            },
                            displayValue = sec.topDisplay ?: "",
                            onDisplayChange = { newTopDisplay ->
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(secondaries = currentSec.copy(topDisplay = newTopDisplay.ifEmpty { null }))
                                }
                            },
                            onPickSvg = {
                                pickSvg { svgText ->
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(topDisplay = svgText.ifEmpty { null }))
                                    }
                                }
                            },
                            onClearDisplay = {
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(secondaries = currentSec.copy(topDisplay = null))
                                }
                            }
                        )

                        SecondaryDirectionEditor(
                            title = "swipe down",
                            contentValue = sec.bottom ?: "",
                            onContentChange = { newBottom ->
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(secondaries = currentSec.copy(bottom = newBottom.ifEmpty { null }))
                                }
                            },
                            displayValue = sec.bottomDisplay ?: "",
                            onDisplayChange = { newBottomDisplay ->
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(secondaries = currentSec.copy(bottomDisplay = newBottomDisplay.ifEmpty { null }))
                                }
                            },
                            onPickSvg = {
                                pickSvg { svgText ->
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(bottomDisplay = svgText.ifEmpty { null }))
                                    }
                                }
                            },
                            onClearDisplay = {
                                updateKey(currentKeyId) {
                                    val currentSec = it.secondaries ?: SecondaryBindings()
                                    it.copy(secondaries = currentSec.copy(bottomDisplay = null))
                                }
                            }
                        )

                        SecondaryDirectionEditor(
                            title = if (isFirstColumn) "swipe left (edge disabled)" else "swipe left",
                            contentValue = if (isFirstColumn) "" else (sec.left ?: ""),
                            onContentChange = { newLeft ->
                                if (!isFirstColumn) {
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(left = newLeft.ifEmpty { null }))
                                    }
                                }
                            },
                            displayValue = if (isFirstColumn) "" else (sec.leftDisplay ?: ""),
                            onDisplayChange = { newLeftDisplay ->
                                if (!isFirstColumn) {
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(leftDisplay = newLeftDisplay.ifEmpty { null }))
                                    }
                                }
                            },
                            onPickSvg = {
                                pickSvg { svgText ->
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(leftDisplay = svgText.ifEmpty { null }))
                                    }
                                }
                            },
                            onClearDisplay = {
                                if (!isFirstColumn) {
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(leftDisplay = null))
                                    }
                                }
                            },
                            enabled = !isFirstColumn
                        )

                        SecondaryDirectionEditor(
                            title = if (isLastColumn) "swipe right (edge disabled)" else "swipe right",
                            contentValue = if (isLastColumn) "" else (sec.right ?: ""),
                            onContentChange = { newRight ->
                                if (!isLastColumn) {
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(right = newRight.ifEmpty { null }))
                                    }
                                }
                            },
                            displayValue = if (isLastColumn) "" else (sec.rightDisplay ?: ""),
                            onDisplayChange = { newRightDisplay ->
                                if (!isLastColumn) {
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(rightDisplay = newRightDisplay.ifEmpty { null }))
                                    }
                                }
                            },
                            onPickSvg = {
                                pickSvg { svgText ->
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(rightDisplay = svgText.ifEmpty { null }))
                                    }
                                }
                            },
                            onClearDisplay = {
                                if (!isLastColumn) {
                                    updateKey(currentKeyId) {
                                        val currentSec = it.secondaries ?: SecondaryBindings()
                                        it.copy(secondaries = currentSec.copy(rightDisplay = null))
                                    }
                                }
                            },
                            enabled = !isLastColumn
                        )
                    }
                }
            }
            }
        }
    }
}

fun getAvailableSpaceLanguages(context: Context): List<Pair<String, String>> {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val imInfo = imm.inputMethodList.find { it.packageName == context.packageName }
    val enabled = if (imInfo != null) {
        imm.getEnabledInputMethodSubtypeList(imInfo, true)
    } else {
        emptyList()
    }

    if (enabled.size > 1 && imInfo != null) {
        return enabled.map { subtype ->
            val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                subtype.languageTag.ifEmpty { subtype.locale }
            } else {
                subtype.locale
            }
            val extra = subtype.extraValue
            val langKey = when {
                tag.startsWith("vi", ignoreCase = true) && extra.contains("vni", ignoreCase = true) -> "vni"
                tag.startsWith("vi", ignoreCase = true) -> "telex"
                else -> "en"
            }
            val displayName = subtype.getDisplayName(
                context,
                context.packageName,
                imInfo.serviceInfo.applicationInfo
            ).toString()
            langKey to displayName
        }.distinctBy { it.first }
    }

    return listOf(
        "en" to context.getString(R.string.subtype_en_us),
        "telex" to context.getString(R.string.subtype_vi_telex),
        "vni" to context.getString(R.string.subtype_vi_vni)
    )
}

@Composable
fun rememberIsOverThreeLines(value: String, availableWidthPx: Int): Boolean {
    val textMeasurer = rememberTextMeasurer()
    val textStyle = LocalTextStyle.current
    return remember(value, availableWidthPx, textStyle) {
        if (value.isEmpty()) {
            false
        } else if (value.count { it == '\n' } >= 3) {
            true
        } else if (availableWidthPx > 0) {
            textMeasurer.measure(
                text = value,
                style = textStyle,
                constraints = Constraints(maxWidth = availableWidthPx)
            ).lineCount > 3
        } else {
            false
        }
    }
}

@Composable
fun ModifierDisplayField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onPickSvg: () -> Unit,
    enabled: Boolean = true
) {
    var isCollapsed by remember { mutableStateOf(false) }
    var containerWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val horizontalPaddingPx = with(density) { 32.dp.roundToPx() }
    val minWidthPx = with(density) { 80.dp.roundToPx() }
    val isLongText = rememberIsOverThreeLines(
        value = value,
        availableWidthPx = (containerWidthPx - horizontalPaddingPx).coerceAtLeast(minWidthPx)
    )
    val effectiveCollapsed = isCollapsed && isLongText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { containerWidthPx = it.width },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.weight(1f)
            )
            if (enabled) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLongText) {
                        TextButton(
                            onClick = { isCollapsed = !isCollapsed },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(
                                text = if (effectiveCollapsed) "expand" else "shrink",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    TextButton(
                        onClick = onPickSvg,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("open SVG", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = effectiveCollapsed,
            maxLines = if (effectiveCollapsed) 1 else Int.MAX_VALUE,
            placeholder = { Text(placeholder) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SecondaryDirectionEditor(
    title: String,
    contentValue: String,
    onContentChange: (String) -> Unit,
    displayValue: String,
    onDisplayChange: (String) -> Unit,
    onPickSvg: () -> Unit,
    onClearDisplay: () -> Unit,
    enabled: Boolean = true
) {
    var isCollapsed by remember { mutableStateOf(false) }
    var containerWidthPx by remember { mutableStateOf(0) }
    var payloadFocused by remember { mutableStateOf(false) }
    var hadPayloadFocus by remember { mutableStateOf(false) }
    val latestContent by rememberUpdatedState(contentValue)
    val latestDisplay by rememberUpdatedState(displayValue)
    val latestOnClearDisplay by rememberUpdatedState(onClearDisplay)

    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.roundToPx() }
    val horizontalPaddingPx = with(density) { 32.dp.roundToPx() }
    val minWidthPx = with(density) { 60.dp.roundToPx() }
    val isDisplayEnabled = enabled && (contentValue.isNotEmpty() || (displayValue.isNotEmpty() && payloadFocused))
    val activeDisplayValue = if (enabled) displayValue else ""
    val halfWidthPx = (((containerWidthPx - gapPx) / 2) - horizontalPaddingPx).coerceAtLeast(minWidthPx)
    val isLongText = rememberIsOverThreeLines(
        value = activeDisplayValue,
        availableWidthPx = halfWidthPx
    )
    val effectiveCollapsed = isCollapsed && isLongText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { containerWidthPx = it.width },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.weight(1f)
            )
            if (isDisplayEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLongText) {
                        TextButton(
                            onClick = { isCollapsed = !isCollapsed },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(
                                text = if (effectiveCollapsed) "expand" else "shrink",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (contentValue.isNotEmpty()) {
                        TextButton(
                            onClick = onPickSvg,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("open SVG", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (enabled) contentValue else "",
                onValueChange = onContentChange,
                enabled = enabled,
                label = { Text("payload / macro") },
                placeholder = { Text("symbol or [ctrl]c") },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        val nowFocused = focusState.isFocused
                        if (hadPayloadFocus && !nowFocused && latestContent.isEmpty() && latestDisplay.isNotEmpty()) {
                            latestOnClearDisplay()
                        }
                        hadPayloadFocus = nowFocused
                        payloadFocused = nowFocused
                    }
            )
            OutlinedTextField(
                value = activeDisplayValue,
                onValueChange = onDisplayChange,
                enabled = isDisplayEnabled,
                singleLine = effectiveCollapsed,
                maxLines = if (effectiveCollapsed) 1 else Int.MAX_VALUE,
                label = { Text("display / SVG") },
                placeholder = { Text("label or SVG") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

fun resolveAppLabel(context: Context, packageName: String): String? {
    return try {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
        }
        pm.getApplicationLabel(info).toString()
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val preferences = remember { KeyboardPreferences(context) }

    val globalSettings by preferences.globalThemeSettings.collectAsState(initial = ThemeSettings())
    val perAppThemes by preferences.perAppThemes.collectAsState(initial = emptyMap())
    val typedApps by preferences.typedApps.collectAsState(initial = emptyList())
    var browserInstalled by remember { mutableStateOf(isBrowserInstalled(context)) }
    var selectedPackage by remember { mutableStateOf<String?>(null) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val lifecycleOwner = context as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                browserInstalled = isBrowserInstalled(context)
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
        }
    }

    val allApps = remember(typedApps, perAppThemes) {
        (typedApps + perAppThemes.keys).distinct()
    }

    val currentSettings = if (selectedPackage == null) {
        globalSettings
    } else {
        perAppThemes[selectedPackage] ?: globalSettings
    }
    val hasAppOverride = selectedPackage != null && perAppThemes.containsKey(selectedPackage)

    fun saveSettings(updated: ThemeSettings) {
        val targetPkg = selectedPackage
        coroutineScope.launch {
            if (targetPkg == null) {
                preferences.setGlobalThemeSettings(updated)
            } else {
                preferences.setAppTheme(targetPkg, updated)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("theme settings", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text("back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "target application",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "choose global or a specific app you have typed in.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        val selectedLabel = if (selectedPackage == null) {
                            "global (default)"
                        } else {
                            val appName = resolveAppLabel(context, selectedPackage!!)
                            if (appName != null) "$appName (${selectedPackage})" else selectedPackage!!
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { dropdownExpanded = true }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (dropdownExpanded) "▲" else "▼",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "global (default)",
                                        fontWeight = if (selectedPackage == null) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedPackage = null
                                    dropdownExpanded = false
                                }
                            )
                            allApps.forEach { pkg ->
                                val appName = resolveAppLabel(context, pkg)
                                val isCustomized = perAppThemes.containsKey(pkg)
                                val labelText = buildString {
                                    if (appName != null) {
                                        append("$appName ($pkg)")
                                    } else {
                                        append(pkg)
                                    }
                                    if (isCustomized) {
                                        append(" · custom")
                                    }
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = labelText,
                                            fontWeight = if (selectedPackage == pkg) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedPackage = pkg
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedPackage != null) {
                        if (hasAppOverride) {
                            OutlinedButton(
                                onClick = {
                                    val pkg = selectedPackage ?: return@OutlinedButton
                                    coroutineScope.launch {
                                        preferences.removeAppTheme(pkg)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("reset to global")
                            }
                        } else {
                            Text(
                                text = "inheriting global theme. change any option below to customize this app.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            key(selectedPackage) {
                ThemePickerCard(
                    currentMode = currentSettings.themeMode,
                    accentColor = Color(currentSettings.highlightColorLong),
                    onModeSelected = { mode ->
                        saveSettings(currentSettings.copy(themeModeKey = mode.key))
                    }
                )

                ColorPickerCard(
                    currentColorLong = currentSettings.highlightColorLong,
                    enabled = currentSettings.themeMode != KeyboardThemeMode.MATERIAL,
                    onColorChanged = { colorVal ->
                        saveSettings(currentSettings.copy(highlightColorLong = colorVal))
                    }
                )

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "round corners",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (browserInstalled) {
                                    "match the top curve to your device screen's hardware corner radius."
                                } else {
                                    "download \"the browser of oo1 studio\" to enable round corners."
                                },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = browserInstalled && currentSettings.roundCornerEnabled,
                            enabled = browserInstalled,
                            onCheckedChange = { isChecked ->
                                saveSettings(currentSettings.copy(roundCornerEnabled = isChecked))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThemePickerCard(
    currentMode: KeyboardThemeMode,
    accentColor: Color,
    onModeSelected: (KeyboardThemeMode) -> Unit
) {
    val onAccentColor = if (accentColor.luminance() > 0.5f) Color.Black else Color.White
    val options = KeyboardThemeMode.entries

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "keyboard theme",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "choose between follow device, black, white, or Material dynamic colors.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.chunked(2).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowOptions.forEach { mode ->
                            val isSelected = mode == currentMode
                            val bgColor = if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceVariant
                            val textColor = if (isSelected) onAccentColor else MaterialTheme.colorScheme.onSurfaceVariant

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .clickable { onModeSelected(mode) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    color = textColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPickerCard(
    currentColorLong: Long,
    enabled: Boolean = true,
    onColorChanged: (Long) -> Unit
) {
    val currentColor = Color(currentColorLong)
    val onColor = if (currentColor.luminance() > 0.5f) Color.Black else Color.White
    val hexCode = remember(currentColorLong) {
        String.format("#%06X", (currentColorLong and 0xFFFFFFL))
    }
    var hexInput by remember(currentColorLong) { mutableStateOf(hexCode) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "highlight color",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (enabled) {
                    "enter any 6-digit hex code to customize the active modifiers and popup highlight."
                } else {
                    "material theme uses your system dynamic accent color."
                },
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(currentColor)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "sample key $hexCode",
                    color = onColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            OutlinedTextField(
                value = hexInput,
                onValueChange = { input ->
                    hexInput = input
                    val clean = input.removePrefix("#").trim()
                    if (clean.length == 6) {
                        clean.toLongOrNull(16)?.let { parsedRgb ->
                            val fullColor = 0xFF000000L or parsedRgb
                            onColorChanged(fullColor)
                        }
                    }
                },
                enabled = enabled,
                label = { Text("hex color code") },
                placeholder = { Text("#RRGGBB") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}