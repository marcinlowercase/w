package marcinlowercase.w.viewmodel

import android.media.AudioManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import marcinlowercase.w.model.DefaultLayout
import marcinlowercase.w.model.KeyDefinition
import marcinlowercase.w.model.KeyType
import marcinlowercase.w.model.KeyboardThemeMode
import marcinlowercase.w.model.LauncherApp
import marcinlowercase.w.model.LauncherKeyState
import marcinlowercase.w.model.MacroParser
import marcinlowercase.w.model.MacroStep
import marcinlowercase.w.model.PopupDirection
import marcinlowercase.w.model.SecondaryBindings
import marcinlowercase.w.model.ShiftState
import marcinlowercase.w.model.VietnameseEngine
import marcinlowercase.w.model.VietnameseMode

class KeyboardViewModel : ViewModel() {
    val layoutConfig = mutableStateOf(DefaultLayout.create())
    val shiftState = mutableStateOf(ShiftState.OFF)
    val bottomChinPaddingDp = mutableStateOf(32)
    val portraitKeyHeightDp = mutableStateOf(53)
    val landscapeKeyHeightDp = mutableStateOf(38)
    val topCornerRadiusDp = mutableStateOf(0f)
    val topExtraPaddingDp = mutableStateOf(8f)
    val highlightColor = mutableStateOf(Color(0xFF001FFF))
    val fontFamily = mutableStateOf<FontFamily>(FontFamily.Monospace)
    val ctrlArmed = mutableStateOf(false)
    val altArmed = mutableStateOf(false)
    val ctrlShiftArmed = mutableStateOf(false)
    val altShiftArmed = mutableStateOf(false)
    val activePopupKeyId = mutableStateOf<String?>(null)
    val soundEnabled = mutableStateOf(true)
    val outsyncEnabled = mutableStateOf(true)
    val roundCornerEnabled = mutableStateOf(false)
    val themeMode = mutableStateOf(KeyboardThemeMode.SYSTEM)
    val vietnameseMode = mutableStateOf(VietnameseMode.OFF)
  val settingsShortcut = mutableStateOf("[ctrl][alt][shift],")
    val languageSwitchShortcut = mutableStateOf("[ctrl][shift]q")
    val launcherShortcut = mutableStateOf("[ctrl][shift]a")
    val isLauncherMode = mutableStateOf(false)
    val launcherPrefix = mutableStateOf("")
    val launcherApps = mutableStateOf<List<LauncherApp>>(emptyList())
    val launcherVariants = mutableStateOf<List<LauncherApp>>(emptyList())
    var audioManager: AudioManager? = null
    private var lastShiftPressTime = 0L

    fun playKeySound(type: KeyType) {
        if (!soundEnabled.value) return
        val am = audioManager ?: return
        val effect = when (type) {
            KeyType.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
            KeyType.BACKSPACE -> AudioManager.FX_KEYPRESS_DELETE
            KeyType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        am.playSoundEffect(effect)
    }

    var onKeyPressHandler: ((KeyDefinition, Int) -> Boolean)? = null
    var onTextCommitHandler: ((String) -> Unit)? = null
    var onCursorGlideHandler: ((Int, Boolean) -> Boolean)? = null
    var onGlideEndHandler: (() -> Unit)? = null
    var onLaunchAppHandler: ((LauncherApp) -> Unit)? = null

    fun onShiftPressed() {
        val now = System.currentTimeMillis()
        val current = shiftState.value
        shiftState.value = when (current) {
            ShiftState.OFF -> ShiftState.SHIFTED
            ShiftState.SHIFTED -> {
                if (now - lastShiftPressTime < 300L) {
                    ShiftState.CAPS_LOCK
                } else {
                    ShiftState.OFF
                }
            }
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
        lastShiftPressTime = now
    }

    fun resolveDisplayedChar(key: KeyDefinition): String {
        val isShiftOn = shiftState.value != ShiftState.OFF
        val isSingleShifted = shiftState.value == ShiftState.SHIFTED

        return if (key.type == KeyType.CHARACTER) {
            val isNumberKey = key.primaryChar.isNotEmpty() && key.primaryChar.all { it.isDigit() }
            when {
                key.primaryChar.length == 1 && key.primaryChar[0].isLetter() && isShiftOn -> {
                    key.primaryChar.uppercase()
                }
                isSingleShifted && isNumberKey && !key.shiftPrimaryChar.isNullOrEmpty() -> {
                    key.shiftPrimaryChar
                }
                else -> key.primaryChar
            }
        } else if (key.type == KeyType.MODIFIER) {
            when (key.id) {
                "ctrl" -> if (ctrlShiftArmed.value || isShiftOn) "CTRL" else "ctrl"
                "alt" -> if (altShiftArmed.value || isShiftOn) "ALT" else "alt"
                else -> if (isShiftOn) key.primaryChar.uppercase() else key.primaryChar.lowercase()
            }
        } else {
            key.primaryChar
        }
    }

    fun onCtrlPressed() {
        if (ctrlArmed.value) {
            ctrlArmed.value = false
            ctrlShiftArmed.value = false
        } else {
            ctrlArmed.value = true
            if (shiftState.value == ShiftState.SHIFTED) {
                ctrlShiftArmed.value = true
                shiftState.value = ShiftState.OFF
            }
        }
    }

    fun onAltPressed() {
        if (altArmed.value) {
            altArmed.value = false
            altShiftArmed.value = false
        } else {
            altArmed.value = true
            if (shiftState.value == ShiftState.SHIFTED) {
                altShiftArmed.value = true
                shiftState.value = ShiftState.OFF
            }
        }
    }

    fun toggleModifier(modId: String) {
        when (modId) {
            "ctrl" -> {
                ctrlArmed.value = !ctrlArmed.value
                ctrlShiftArmed.value = false
            }
            "alt" -> {
                altArmed.value = !altArmed.value
                altShiftArmed.value = false
            }
            "shift" -> {
                shiftState.value = if (shiftState.value == ShiftState.OFF) {
                    ShiftState.SHIFTED
                } else {
                    ShiftState.OFF
                }
            }
        }
    }

    private fun clearTransientModifiers() {
        ctrlArmed.value = false
        ctrlShiftArmed.value = false
        altArmed.value = false
        altShiftArmed.value = false
        if (shiftState.value == ShiftState.SHIFTED) {
            shiftState.value = ShiftState.OFF
        }
    }

      fun clearAllModifiers() {
        ctrlArmed.value = false
        ctrlShiftArmed.value = false
        altArmed.value = false
        altShiftArmed.value = false
        shiftState.value = ShiftState.OFF
        activePopupKeyId.value = null
    }

    fun enterLauncherMode() {
        isLauncherMode.value = true
        launcherPrefix.value = ""
        launcherVariants.value = emptyList()
        activePopupKeyId.value = null
    }

    fun exitLauncherMode() {
        isLauncherMode.value = false
        launcherPrefix.value = ""
        launcherVariants.value = emptyList()
        activePopupKeyId.value = null
    }

    fun handleLauncherBackspace() {
        if (launcherVariants.value.isNotEmpty()) {
            launcherVariants.value = emptyList()
        } else if (launcherPrefix.value.isNotEmpty()) {
            launcherPrefix.value = launcherPrefix.value.dropLast(1)
        }
    }

    private fun resolveLauncherCandidate(rawChar: String): String {
        val prefix = launcherPrefix.value
        val ch = rawChar.lowercase()
        val literal = prefix + ch
        val mode = vietnameseMode.value
        if (ch.length == 1 && mode != VietnameseMode.OFF && prefix.isNotEmpty()) {
            val apps = launcherApps.value
            if (apps.any { it.normalizedLabel.startsWith(literal) }) {
                return literal
            }
            val transformed = VietnameseEngine.transform(prefix, ch[0], mode)?.lowercase()
            if (transformed != null && apps.any { it.normalizedLabel.startsWith(transformed) }) {
                return transformed
            }
        }
        return literal
    }

    private fun variantIndexForKey(key: KeyDefinition): Int? {
        if (key.type != KeyType.CHARACTER || key.primaryChar.length != 1) return null
        return when (key.primaryChar[0]) {
            '1' -> 0
            '2' -> 1
            '3' -> 2
            '4' -> 3
            '5' -> 4
            '6' -> 5
            '7' -> 6
            '8' -> 7
            '9' -> 8
            '0' -> 9
            else -> null
        }
    }

    private fun classifyMatches(matches: List<LauncherApp>): LauncherKeyState {
        if (matches.isEmpty()) return LauncherKeyState.Disabled
        val firstLabel = matches[0].normalizedLabel
        val allSameName = matches.all { it.normalizedLabel == firstLabel }
        return if (allSameName) {
            LauncherKeyState.SingleApp(app = matches[0], variants = matches)
        } else {
            LauncherKeyState.Continue
        }
    }

    fun resolveCharacterLauncherState(key: KeyDefinition): LauncherKeyState {
        val variants = launcherVariants.value
        if (variants.isNotEmpty()) {
            val idx = variantIndexForKey(key) ?: return LauncherKeyState.Disabled
            val app = variants.getOrNull(idx) ?: return LauncherKeyState.Disabled
            return LauncherKeyState.SingleApp(app = app, variants = listOf(app))
        }

        val resolved = resolveDisplayedChar(key)
        if (resolved.isEmpty() || MacroParser.hasMacroSyntax(resolved)) {
            return LauncherKeyState.Disabled
        }

        val candidate = resolveLauncherCandidate(resolved)
        val matches = launcherApps.value.filter { it.normalizedLabel.startsWith(candidate) }
        return classifyMatches(matches)
    }

    fun resolveSpaceLauncherState(): LauncherKeyState {
        if (launcherVariants.value.isNotEmpty()) return LauncherKeyState.Disabled
        val candidate = launcherPrefix.value + " "
        val matches = launcherApps.value.filter { it.normalizedLabel.startsWith(candidate) }
        return classifyMatches(matches)
    }

    fun resolveEnterLauncherState(): LauncherKeyState {
        if (launcherVariants.value.isNotEmpty()) return LauncherKeyState.Disabled
        val prefix = launcherPrefix.value
        if (prefix.isEmpty()) return LauncherKeyState.Disabled
        val exactMatches = launcherApps.value.filter { it.normalizedLabel == prefix }
        return classifyMatches(exactMatches)
    }

    fun handleLauncherKeyTap(key: KeyDefinition): Boolean {
        val state = when (key.type) {
            KeyType.CHARACTER -> resolveCharacterLauncherState(key)
            KeyType.SPACE -> resolveSpaceLauncherState()
            KeyType.ENTER -> resolveEnterLauncherState()
            else -> return false
        }

        when (state) {
            LauncherKeyState.Disabled -> return false
            is LauncherKeyState.SingleApp -> {
                if (state.variants.size == 1) {
                    val app = state.variants[0]
                    exitLauncherMode()
                    clearAllModifiers()
                    onLaunchAppHandler?.invoke(app)
                } else {
                    launcherVariants.value = state.variants
                }
                return true
            }
            LauncherKeyState.Continue -> {
                when (key.type) {
                    KeyType.SPACE -> launcherPrefix.value = launcherPrefix.value + " "
                    KeyType.CHARACTER -> {
                        val resolved = resolveDisplayedChar(key)
                        launcherPrefix.value = resolveLauncherCandidate(resolved)
                        if (shiftState.value == ShiftState.SHIFTED) {
                            shiftState.value = ShiftState.OFF
                        }
                    }
                    else -> {}
                }
                return true
            }
        }
    }

    private fun executeMacro(command: String) {
        val steps = MacroParser.parse(command)
        if (steps.isEmpty()) return

        viewModelScope.launch {
            for (index in steps.indices) {
                val step = steps[index]
                var didDispatch = false
                when (step) {
                    is MacroStep.SpecialKey -> when (step.token) {
                        "ctrl" -> toggleModifier("ctrl")
                        "alt" -> toggleModifier("alt")
                        "shift" -> toggleModifier("shift")
                        "caps" -> {
                            shiftState.value = if (shiftState.value == ShiftState.CAPS_LOCK) {
                                ShiftState.OFF
                            } else {
                                ShiftState.CAPS_LOCK
                            }
                        }
                        "enter" -> {
                            dispatchSingleKey(KeyDefinition("enter", "↵", type = KeyType.ENTER))
                            didDispatch = true
                        }
                        "backspace" -> {
                            dispatchSingleKey(KeyDefinition("backspace", "⌫", type = KeyType.BACKSPACE))
                            didDispatch = true
                        }
                        "tab" -> {
                            dispatchSingleKey(KeyDefinition("tab", "TAB", type = KeyType.MODIFIER))
                            didDispatch = true
                        }
                        "esc" -> {
                            dispatchSingleKey(KeyDefinition("esc", "ESC", type = KeyType.MODIFIER))
                            didDispatch = true
                        }
                        "space" -> {
                            dispatchSingleKey(KeyDefinition("space", " ", type = KeyType.SPACE))
                            didDispatch = true
                        }
                        "del" -> {
                            dispatchSingleKey(KeyDefinition("del", "DEL", type = KeyType.BACKSPACE), forceForwardDel = true)
                            didDispatch = true
                        }
                        "left", "right", "up", "down", "home", "end" -> {
                            dispatchSingleKey(KeyDefinition(step.token, step.token.uppercase(), type = KeyType.ARROW))
                            didDispatch = true
                        }
                    }
                    is MacroStep.Character -> {
                        val chStr = step.char.toString()
                        dispatchSingleKey(KeyDefinition(id = chStr, primaryChar = chStr, type = KeyType.CHARACTER))
                        didDispatch = true
                    }
                }
                if (didDispatch && index < steps.lastIndex) {
                    delay(40L)
                }
            }
        }
    }

    private fun dispatchSingleKey(key: KeyDefinition, forceForwardDel: Boolean = false): Boolean {
        val resolvedPayload = resolveDisplayedChar(key)
        var metaState = 0
        if (ctrlArmed.value) {
            metaState = metaState or android.view.KeyEvent.META_CTRL_ON or android.view.KeyEvent.META_CTRL_LEFT_ON
        }
        if (altArmed.value) {
            metaState = metaState or android.view.KeyEvent.META_ALT_ON or android.view.KeyEvent.META_ALT_LEFT_ON
        }
        val hadCtrlOrAlt = ctrlArmed.value || altArmed.value
        val applyShiftMeta = forceForwardDel || ctrlShiftArmed.value || altShiftArmed.value ||
            (shiftState.value == ShiftState.SHIFTED && (hadCtrlOrAlt || key.type != KeyType.CHARACTER))
        if (applyShiftMeta) {
            metaState = metaState or android.view.KeyEvent.META_SHIFT_ON or android.view.KeyEvent.META_SHIFT_LEFT_ON
        }

        val resolved = key.copy(primaryChar = resolvedPayload)
        val handled = onKeyPressHandler?.invoke(resolved, metaState) ?: false

        clearTransientModifiers()
        return handled
    }

    fun pressKey(key: KeyDefinition): Boolean {
        if (key.type == KeyType.SHIFT) {
            onShiftPressed()
            return true
        }

        if (key.id == "ctrl") {
            onCtrlPressed()
            return true
        }

        if (key.id == "alt") {
            onAltPressed()
            return true
        }

        val resolvedPayload = resolveDisplayedChar(key)
        if (MacroParser.hasMacroSyntax(resolvedPayload)) {
            executeMacro(resolvedPayload)
            return true
        }

        return dispatchSingleKey(key)
    }

    fun selectPopup(symbol: String) {
        val payload = symbol
        val hasModifiers = ctrlArmed.value || altArmed.value || ctrlShiftArmed.value || altShiftArmed.value
        if (MacroParser.hasMacroSyntax(payload)) {
            executeMacro(payload)
            return
        } else if (hasModifiers) {
            var metaState = 0
            if (ctrlArmed.value) {
                metaState = metaState or android.view.KeyEvent.META_CTRL_ON or android.view.KeyEvent.META_CTRL_LEFT_ON
            }
            if (altArmed.value) {
                metaState = metaState or android.view.KeyEvent.META_ALT_ON or android.view.KeyEvent.META_ALT_LEFT_ON
            }
            if (ctrlShiftArmed.value || altShiftArmed.value || shiftState.value == ShiftState.SHIFTED) {
                metaState = metaState or android.view.KeyEvent.META_SHIFT_ON or android.view.KeyEvent.META_SHIFT_LEFT_ON
            }
            val secondaryKey = KeyDefinition(
                id = payload,
                primaryChar = payload,
                type = KeyType.CHARACTER
            )
            val handled = onKeyPressHandler?.invoke(secondaryKey, metaState) ?: false
            if (!handled) {
                onTextCommitHandler?.invoke(payload)
            }
        } else {
            onTextCommitHandler?.invoke(payload)
        }
        clearTransientModifiers()
    }

    fun glideCursor(delta: Int): Boolean {
        return onCursorGlideHandler?.invoke(delta, shiftState.value != ShiftState.OFF) ?: false
    }

    fun onGlideEnd() {
        if (shiftState.value == ShiftState.SHIFTED) {
            shiftState.value = ShiftState.OFF
        }
        onGlideEndHandler?.invoke()
    }

    fun getKey(keyId: String): KeyDefinition {
        return layoutConfig.value.rows.flatMap { it.keys }.find { it.id == keyId }
            ?: layoutConfig.value.ribbon.find { it.id == keyId }
            ?: KeyDefinition(id = keyId, primaryChar = keyId)
    }

    fun commitSecondary(keyId: String, direction: PopupDirection) {
        val currentKey = getKey(keyId)
        val sec = when {
            currentKey.secondaries?.hasOptions() == true -> currentKey.secondaries
            currentKey.popups.isNotEmpty() -> when (currentKey.popups.size) {
                1 -> SecondaryBindings(center = currentKey.popups[0])
                2 -> SecondaryBindings(center = currentKey.popups[0], right = currentKey.popups[1])
                3 -> SecondaryBindings(center = currentKey.popups[0], top = currentKey.popups[1], right = currentKey.popups[2])
                4 -> SecondaryBindings(center = currentKey.popups[0], top = currentKey.popups[1], right = currentKey.popups[2], bottom = currentKey.popups[3])
                else -> SecondaryBindings(center = currentKey.popups[0], top = currentKey.popups[1], right = currentKey.popups[2], bottom = currentKey.popups[3], left = currentKey.popups[4])
            }
            else -> null
        }
        val symbol = sec?.get(direction) ?: sec?.center
        if (symbol != null) {
            selectPopup(symbol)
        }
    }
}