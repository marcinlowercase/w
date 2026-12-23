package marcinlowercase.w.model

sealed interface MacroStep {
    data class SpecialKey(val token: String) : MacroStep
    data class Character(val char: Char) : MacroStep
}

object MacroParser {
    val specialTokens = setOf(
        "ctrl", "control", "alt", "shift", "caps",
        "enter", "backspace", "esc", "tab", "space",
        "del", "delete", "left", "right", "up", "down", "home", "end"
    )

    fun hasMacroSyntax(text: String): Boolean {
        if (text.length <= 1) return false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length && (text[i + 1] == '[' || text[i + 1] == '\\')) {
                return true
            }
            if (c == '[') {
                val closeIdx = text.indexOf(']', i + 1)
                if (closeIdx > i + 1) {
                    val token = text.substring(i + 1, closeIdx).trim().lowercase()
                    if (token in specialTokens) {
                        return true
                    }
                }
            }
            i++
        }
        return false
    }

    fun parse(input: String): List<MacroStep> {
        val steps = mutableListOf<MacroStep>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (c == '\\') {
                if (i + 1 < input.length) {
                    steps.add(MacroStep.Character(input[i + 1]))
                    i += 2
                } else {
                    steps.add(MacroStep.Character('\\'))
                    i++
                }
                continue
            }
            if (c == '[') {
                val closeIdx = input.indexOf(']', i + 1)
                if (closeIdx > i + 1) {
                    val token = input.substring(i + 1, closeIdx).trim().lowercase()
                    if (token in specialTokens) {
                        val normalized = when (token) {
                            "control" -> "ctrl"
                            "delete" -> "del"
                            else -> token
                        }
                        steps.add(MacroStep.SpecialKey(normalized))
                        i = closeIdx + 1
                        continue
                    }
                }
            }
            steps.add(MacroStep.Character(c))
            i++
        }
        return steps
    }
}
