package marcinlowercase.w.ui

import android.content.res.Configuration
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import java.util.Locale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import marcinlowercase.w.model.KeyDefinition
import marcinlowercase.w.model.KeyType
import marcinlowercase.w.model.KeyboardThemeMode
import marcinlowercase.w.model.LauncherKeyState
import marcinlowercase.w.model.PopupDirection
import marcinlowercase.w.model.SecondaryBindings
import kotlin.time.Duration.Companion.milliseconds

object KeyboardDimens {
    val popupHeadroom = 300.dp
    val keyHeight = 53.dp
    val rowGap = 4.dp
    val keyGap = 4.dp
    val ribbonHeight = 38.dp
    val keyCornerRadius = 12.dp

    @Volatile
    var measuredHeadroomPx: Int = -1
}

data class KeyboardColors(
    val background: Color,
    val characterKey: Color,
    val modifierKey: Color,
    val enterKey: Color,
    val spaceKey: Color,
    val keyPressed: Color,
    val ribbon: Color,
    val textOnCharacter: Color,
    val textOnModifier: Color,
    val textOnEnter: Color,
    val hint: Color,
    val popupBackground: Color,
    val popupText: Color,
    val highlight: Color,
    val onHighlight: Color
)

val LocalKeyboardViewModel = staticCompositionLocalOf<marcinlowercase.w.viewmodel.KeyboardViewModel> {
    error("No KeyboardViewModel provided")
}

val LocalKeyboardColors = staticCompositionLocalOf<KeyboardColors> {
    error("No KeyboardColors provided")
}

val LocalKeyHeight = staticCompositionLocalOf<Dp> {
    KeyboardDimens.keyHeight
}

val LocalModifierBounds = staticCompositionLocalOf<MutableMap<String, Rect>> {
    mutableMapOf()
}

@Composable
fun resolveKeyboardColors(
    mode: KeyboardThemeMode,
    userHighlightColor: Color
): KeyboardColors {
    val isSystemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    fun blackPalette(): KeyboardColors {
        val onHighlight = if (userHighlightColor.luminance() > 0.5f) Color.Black else Color.White
        return KeyboardColors(
            background = Color.Black,
            characterKey = Color(0xFF1C1C1E),
            modifierKey = Color(0xFF2C2C2E),
            enterKey = Color(0xFF2C2C2E),
            spaceKey = Color(0xFF1C1C1E),
            keyPressed = Color.Black,
            ribbon = Color(0xFF1C1C1E),
            textOnCharacter = Color.White,
            textOnModifier = Color.White,
            textOnEnter = Color.White,
            hint = Color(0xFF8E8E93),
            popupBackground = Color(0xFF1C1C1E),
            popupText = Color.White,
            highlight = userHighlightColor,
            onHighlight = onHighlight
        )
    }

    fun whitePalette(): KeyboardColors {
        val onHighlight = if (userHighlightColor.luminance() > 0.5f) Color.Black else Color.White
        return KeyboardColors(
            background = Color.White,
            characterKey = Color(0xFFEEEEEE),
            modifierKey = Color(0xFFDCE0E5),
            enterKey = Color(0xFFDCE0E5),
            spaceKey = Color(0xFFEEEEEE),
            keyPressed = Color.White,
            ribbon = Color(0xFFEEEEEE),
            textOnCharacter = Color.Black,
            textOnModifier = Color.Black,
            textOnEnter = Color.Black,
            hint = Color(0xFF9CA3AF),
            popupBackground = Color(0xFFEEEEEE),
            popupText = Color.Black,
            highlight = userHighlightColor,
            onHighlight = onHighlight
        )
    }

    return when (mode) {
        KeyboardThemeMode.SYSTEM -> if (isSystemDark) blackPalette() else whitePalette()
        KeyboardThemeMode.BLACK -> blackPalette()
        KeyboardThemeMode.WHITE -> whitePalette()
        KeyboardThemeMode.MATERIAL -> {
            val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isSystemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isSystemDark) darkColorScheme() else lightColorScheme()
            }
            if (isSystemDark) {
                KeyboardColors(
                    background = scheme.surfaceContainerLow,
                    characterKey = scheme.surfaceContainerHigh,
                    modifierKey = scheme.secondaryContainer,
                    enterKey = scheme.primaryContainer,
                    spaceKey = scheme.surfaceContainerHigh,
                    keyPressed = scheme.surfaceContainerHighest,
                    ribbon = scheme.surfaceContainerHigh,
                    textOnCharacter = scheme.onSurface,
                    textOnModifier = scheme.onSecondaryContainer,
                    textOnEnter = scheme.onPrimaryContainer,
                    hint = scheme.onSurfaceVariant,
                    popupBackground = scheme.surfaceContainerHighest,
                    popupText = scheme.onSurface,
                    highlight = scheme.primary,
                    onHighlight = scheme.onPrimary
                )
            } else {
                KeyboardColors(
                    background = scheme.surfaceContainer,
                    characterKey = scheme.surfaceContainerLowest,
                    modifierKey = scheme.secondaryContainer,
                    enterKey = scheme.primaryContainer,
                    spaceKey = scheme.surfaceContainerLowest,
                    keyPressed = scheme.surfaceContainerHigh,
                    ribbon = scheme.surfaceContainerLowest,
                    textOnCharacter = scheme.onSurface,
                    textOnModifier = scheme.onSecondaryContainer,
                    textOnEnter = scheme.onPrimaryContainer,
                    hint = scheme.onSurfaceVariant,
                    popupBackground = scheme.surfaceContainerLowest,
                    popupText = scheme.onSurface,
                    highlight = scheme.primary,
                    onHighlight = scheme.onPrimary
                )
            }
        }
    }
}

fun isSvgOrPath(text: String?): Boolean {
    if (text.isNullOrBlank()) return false
    val trimmed = text.trim()
    return trimmed.startsWith("<svg", ignoreCase = true) ||
            trimmed.startsWith("<path", ignoreCase = true) ||
            trimmed.contains(" d=\"", ignoreCase = true) ||
            trimmed.contains(" d='", ignoreCase = true) ||
            (trimmed.length > 2 && (trimmed.startsWith("M") || trimmed.startsWith("m")) && trimmed.any { it.isDigit() })
}

private data class ParsedSvgShape(
    val path: Path,
    val isFilled: Boolean,
    val strokeWidth: Float?,
    val strokeCap: StrokeCap = StrokeCap.Butt,
    val strokeJoin: StrokeJoin = StrokeJoin.Miter,
    val clipMaskPath: Path? = null
)

private data class ParsedSvg(
    val width: Float,
    val height: Float,
    val shapes: List<ParsedSvgShape>
)

private fun sanitizePathData(rawPath: String): String {
    val sciRegex = Regex("""[-+]?\d*\.?\d+[eE][-+]?\d+""")
    return sciRegex.replace(rawPath) { match ->
        val value = match.value.toDoubleOrNull() ?: 0.0
        String.format(Locale.US, "%.6f", value)
    }
}

private fun extractSvgAttr(attrs: String, name: String): String? {
    val regex = Regex("""(?:^|\s)$name\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    return regex.find(attrs)?.groupValues?.getOrNull(1)?.trim()
}

private fun parseSvgDocument(raw: String): ParsedSvg? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    var vpWidth = 24f
    var vpHeight = 24f
    val viewBoxRegex = Regex(
        """viewBox\s*=\s*["']\s*[-+]?[\d.]+\s+[-+]?[\d.]+\s+([\d.]+)\s+([\d.]+)\s*["']""",
        RegexOption.IGNORE_CASE
    )
    val viewBoxMatch = viewBoxRegex.find(trimmed)
    if (viewBoxMatch != null) {
        val w = viewBoxMatch.groupValues.getOrNull(1)?.toFloatOrNull()
        val h = viewBoxMatch.groupValues.getOrNull(2)?.toFloatOrNull()
        if (w != null && w > 0f && h != null && h > 0f) {
            vpWidth = w
            vpHeight = h
        }
    }

    val svgOpenAttrs = Regex("""<svg\b([^>]*)>""", RegexOption.IGNORE_CASE)
        .find(trimmed)?.groupValues?.getOrNull(1) ?: ""
    if (viewBoxMatch == null && svgOpenAttrs.isNotEmpty()) {
        val w = extractSvgAttr(svgOpenAttrs, "width")?.toFloatOrNull()
        val h = extractSvgAttr(svgOpenAttrs, "height")?.toFloatOrNull()
        if (w != null && w > 0f && h != null && h > 0f) {
            vpWidth = w
            vpHeight = h
        }
    }

    val rootFill = extractSvgAttr(svgOpenAttrs, "fill") ?: "black"
    val rootStroke = extractSvgAttr(svgOpenAttrs, "stroke") ?: "none"
    val rootStrokeWidth = extractSvgAttr(svgOpenAttrs, "stroke-width")?.toFloatOrNull() ?: 1f

    val masks = mutableMapOf<String, Path>()
    val maskBlockRegex = Regex(
        """<mask\b([^>]*)>(.*?)</mask>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    val pathTagRegex = Regex("""<path\b([^>]*)>""", RegexOption.IGNORE_CASE)
    maskBlockRegex.findAll(trimmed).forEach { match ->
        val maskAttrs = match.groupValues[1]
        val maskBody = match.groupValues[2]
        val maskId = extractSvgAttr(maskAttrs, "id") ?: return@forEach
        val combinedMaskPath = Path()
        var hasMaskShape = false
        pathTagRegex.findAll(maskBody).forEach { pMatch ->
            val pAttrs = pMatch.groupValues[1].trimEnd('/')
            val d = extractSvgAttr(pAttrs, "d") ?: return@forEach
            runCatching {
                val parser = PathParser()
                parser.parsePathString(sanitizePathData(d))
                combinedMaskPath.addPath(parser.toPath())
                hasMaskShape = true
            }
        }
        if (hasMaskShape) {
            masks[maskId] = combinedMaskPath
        }
    }

    val body = trimmed
        .replace(maskBlockRegex, "")
        .replace(
            Regex("""<defs\b[^>]*>.*?</defs>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)),
            ""
        )
        .replace(
            Regex("""<clipPath\b[^>]*>.*?</clipPath>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)),
            ""
        )

    val shapes = mutableListOf<ParsedSvgShape>()
    val shapeRegex = Regex("""<(path|rect|circle|ellipse|line|polygon|polyline)\b([^>]*)>""", RegexOption.IGNORE_CASE)
    shapeRegex.findAll(body).forEach { match ->
        val tag = match.groupValues[1].lowercase()
        val attrs = match.groupValues[2].trimEnd('/')

        val path = when (tag) {
            "path" -> {
                val d = extractSvgAttr(attrs, "d") ?: return@forEach
                runCatching {
                    val parser = PathParser()
                    parser.parsePathString(sanitizePathData(d))
                    parser.toPath()
                }.getOrNull() ?: return@forEach
            }
            "rect" -> {
                val x = extractSvgAttr(attrs, "x")?.toFloatOrNull() ?: 0f
                val y = extractSvgAttr(attrs, "y")?.toFloatOrNull() ?: 0f
                val w = extractSvgAttr(attrs, "width")?.toFloatOrNull() ?: 0f
                val h = extractSvgAttr(attrs, "height")?.toFloatOrNull() ?: 0f
                val rx = extractSvgAttr(attrs, "rx")?.toFloatOrNull() ?: 0f
                val ry = extractSvgAttr(attrs, "ry")?.toFloatOrNull() ?: rx
                if (w <= 0f || h <= 0f) return@forEach
                Path().apply {
                    if (rx > 0f || ry > 0f) {
                        addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(rx, ry)))
                    } else {
                        addRect(Rect(x, y, x + w, y + h))
                    }
                }
            }
            "circle" -> {
                val cx = extractSvgAttr(attrs, "cx")?.toFloatOrNull() ?: 0f
                val cy = extractSvgAttr(attrs, "cy")?.toFloatOrNull() ?: 0f
                val r = extractSvgAttr(attrs, "r")?.toFloatOrNull() ?: 0f
                if (r <= 0f) return@forEach
                Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
            }
            "ellipse" -> {
                val cx = extractSvgAttr(attrs, "cx")?.toFloatOrNull() ?: 0f
                val cy = extractSvgAttr(attrs, "cy")?.toFloatOrNull() ?: 0f
                val rx = extractSvgAttr(attrs, "rx")?.toFloatOrNull() ?: 0f
                val ry = extractSvgAttr(attrs, "ry")?.toFloatOrNull() ?: 0f
                if (rx <= 0f || ry <= 0f) return@forEach
                Path().apply { addOval(Rect(cx - rx, cy - ry, cx + rx, cy + ry)) }
            }
            "line" -> {
                val x1 = extractSvgAttr(attrs, "x1")?.toFloatOrNull() ?: 0f
                val y1 = extractSvgAttr(attrs, "y1")?.toFloatOrNull() ?: 0f
                val x2 = extractSvgAttr(attrs, "x2")?.toFloatOrNull() ?: 0f
                val y2 = extractSvgAttr(attrs, "y2")?.toFloatOrNull() ?: 0f
                Path().apply {
                    moveTo(x1, y1)
                    lineTo(x2, y2)
                }
            }
            "polygon", "polyline" -> {
                val pointsRaw = extractSvgAttr(attrs, "points") ?: return@forEach
                val nums = Regex("""[-+]?\d*\.?\d+(?:[eE][-+]?\d+)?""")
                    .findAll(pointsRaw)
                    .mapNotNull { it.value.toFloatOrNull() }
                    .toList()
                if (nums.size < 4) return@forEach
                Path().apply {
                    moveTo(nums[0], nums[1])
                    var i = 2
                    while (i + 1 < nums.size) {
                        lineTo(nums[i], nums[i + 1])
                        i += 2
                    }
                    if (tag == "polygon") close()
                }
            }
            else -> return@forEach
        }

        val transformAttr = extractSvgAttr(attrs, "transform")
        if (!transformAttr.isNullOrEmpty()) {
            val matrix = android.graphics.Matrix()
            val fnRegex = Regex("""(rotate|translate|scale)\s*\(([^)]*)\)""", RegexOption.IGNORE_CASE)
            fnRegex.findAll(transformAttr).forEach { tMatch ->
                val fn = tMatch.groupValues[1].lowercase()
                val args = Regex("""[-+]?\d*\.?\d+(?:[eE][-+]?\d+)?""")
                    .findAll(tMatch.groupValues[2])
                    .mapNotNull { it.value.toFloatOrNull() }
                    .toList()
                when (fn) {
                    "rotate" -> if (args.size >= 3) {
                        matrix.preRotate(args[0], args[1], args[2])
                    } else if (args.size == 1) {
                        matrix.preRotate(args[0])
                    }
                    "translate" -> if (args.size >= 2) {
                        matrix.preTranslate(args[0], args[1])
                    } else if (args.size == 1) {
                        matrix.preTranslate(args[0], 0f)
                    }
                    "scale" -> if (args.size >= 2) {
                        matrix.preScale(args[0], args[1])
                    } else if (args.size == 1) {
                        matrix.preScale(args[0], args[0])
                    }
                }
            }
            path.asAndroidPath().transform(matrix)
        }

        val fillRuleAttr = extractSvgAttr(attrs, "fill-rule")
        if (fillRuleAttr.equals("evenodd", ignoreCase = true)) {
            path.fillType = PathFillType.EvenOdd
        }

        val fillAttr = extractSvgAttr(attrs, "fill") ?: rootFill
        val strokeAttr = extractSvgAttr(attrs, "stroke") ?: rootStroke
        val strokeWidthAttr = extractSvgAttr(attrs, "stroke-width")?.toFloatOrNull() ?: rootStrokeWidth
        val strokeCap = when (extractSvgAttr(attrs, "stroke-linecap")?.lowercase()) {
            "round" -> StrokeCap.Round
            "square" -> StrokeCap.Square
            else -> StrokeCap.Butt
        }
        val strokeJoin = when (extractSvgAttr(attrs, "stroke-linejoin")?.lowercase()) {
            "round" -> StrokeJoin.Round
            "bevel" -> StrokeJoin.Bevel
            else -> StrokeJoin.Miter
        }

        val isFilled = !fillAttr.equals("none", ignoreCase = true) && !fillAttr.equals("transparent", ignoreCase = true)
        val strokeWidth = if (!strokeAttr.equals("none", ignoreCase = true) && !strokeAttr.equals("transparent", ignoreCase = true)) {
            strokeWidthAttr
        } else {
            null
        }

        val maskAttr = extractSvgAttr(attrs, "mask")
        val maskId = maskAttr?.let { Regex("""url\(#([^)]+)\)""").find(it)?.groupValues?.getOrNull(1) }
        val clipMaskPath = maskId?.let { masks[it] }

        if (isFilled || (strokeWidth != null && strokeWidth > 0f)) {
            shapes.add(
                ParsedSvgShape(
                    path = path,
                    isFilled = isFilled,
                    strokeWidth = strokeWidth,
                    strokeCap = strokeCap,
                    strokeJoin = strokeJoin,
                    clipMaskPath = clipMaskPath
                )
            )
        }
    }

    if (shapes.isEmpty() && (trimmed.startsWith("M") || trimmed.startsWith("m"))) {
        runCatching {
            val parser = PathParser()
            parser.parsePathString(sanitizePathData(trimmed))
            shapes.add(ParsedSvgShape(path = parser.toPath(), isFilled = true, strokeWidth = null))
        }
    }

    return if (shapes.isEmpty()) null else ParsedSvg(vpWidth, vpHeight, shapes)
}

@Composable
fun SvgPathIcon(
    raw: String,
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    val parsed = remember(raw) {
        parseSvgDocument(raw)
    }

    if (parsed != null) {
        Canvas(modifier = modifier) {
            val scaleFactor = minOf(size.width / parsed.width, size.height / parsed.height)
            val offsetX = (size.width - (parsed.width * scaleFactor)) / 2f
            val offsetY = (size.height - (parsed.height * scaleFactor)) / 2f
            translate(left = offsetX, top = offsetY) {
                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
                    parsed.shapes.forEach { shape ->
                        val drawShape = {
                            if (shape.isFilled) {
                                drawPath(path = shape.path, color = tint)
                            }
                            if (shape.strokeWidth != null && shape.strokeWidth > 0f) {
                                drawPath(
                                    path = shape.path,
                                    color = tint,
                                    style = Stroke(
                                        width = shape.strokeWidth,
                                        cap = shape.strokeCap,
                                        join = shape.strokeJoin
                                    )
                                )
                            }
                        }
                        if (shape.clipMaskPath != null) {
                            clipPath(path = shape.clipMaskPath) {
                                drawShape()
                            }
                        } else {
                            drawShape()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeyboardView(
    viewModel: marcinlowercase.w.viewmodel.KeyboardViewModel
) {
    val density = LocalDensity.current
    val view = LocalView.current
    var shiftKeyWidthDp by remember { mutableStateOf<Dp?>(null) }

    val config by viewModel.layoutConfig
    val configuration = LocalConfiguration.current
    val activeKeyHeight = if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        viewModel.landscapeKeyHeightDp.value.dp
    } else {
        viewModel.portraitKeyHeightDp.value.dp
    }
    val keyboardColors = resolveKeyboardColors(
        mode = viewModel.themeMode.value,
        userHighlightColor = viewModel.highlightColor.value
    )
    val modifierBounds = remember { mutableMapOf<String, Rect>() }

    CompositionLocalProvider(
        LocalKeyboardViewModel provides viewModel,
        LocalKeyboardColors provides keyboardColors,
        LocalKeyHeight provides activeKeyHeight,
        LocalModifierBounds provides modifierBounds
    ) {
        val keyboardBgColor = keyboardColors.background
        val topCornerRadiusDp = viewModel.topCornerRadiusDp.value.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onSizeChanged { size ->
                        if (KeyboardDimens.measuredHeadroomPx != size.height) {
                            KeyboardDimens.measuredHeadroomPx = size.height
                            view.post { view.requestLayout() }
                        }
                    }
            ) {
                if (topCornerRadiusDp > 0.dp) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(topCornerRadiusDp)
                            .align(Alignment.BottomCenter)
                    ) {
                        val r = size.height.coerceAtMost(size.width / 2f)
                        if (r > 0f) {
                            val w = size.width
                            val leftCornerPath = Path().apply {
                                moveTo(0f, 0f)
                                arcTo(
                                    rect = Rect(0f, -r, 2f * r, r),
                                    startAngleDegrees = 180f,
                                    sweepAngleDegrees = -90f,
                                    forceMoveTo = false
                                )
                                lineTo(r, r + 1f)
                                lineTo(0f, r + 1f)
                                close()
                            }
                            val rightCornerPath = Path().apply {
                                moveTo(w, 0f)
                                arcTo(
                                    rect = Rect(w - 2f * r, -r, w, r),
                                    startAngleDegrees = 0f,
                                    sweepAngleDegrees = 90f,
                                    forceMoveTo = false
                                )
                                lineTo(w - r, r + 1f)
                                lineTo(w, r + 1f)
                                close()
                            }
                            drawPath(path = leftCornerPath, color = keyboardBgColor)
                            drawPath(path = rightCornerPath, color = keyboardBgColor)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(keyboardBgColor)
                    .navigationBarsPadding()
                    .padding(
                        start = KeyboardDimens.keyGap / 2,
                        end = KeyboardDimens.keyGap / 2,
                        top = (KeyboardDimens.keyGap / 2) + viewModel.topExtraPaddingDp.value.dp,
                        bottom = 0.dp
                    )
            ) {
                if (config.ribbon.isNotEmpty()) {
                    RibbonRow(keys = config.ribbon)
                    Spacer(modifier = Modifier.height(KeyboardDimens.rowGap))
                }

                config.rows.forEachIndexed { rowIndex, row ->
                    val isBottomRow = rowIndex == config.rows.lastIndex
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        row.keys.forEach { key ->
                            if (key.type == KeyType.SPACER) {
                                Spacer(modifier = Modifier.weight(key.weight))
                            } else {
                                val isUnifiedModifier = key.id == "ctrl" || key.id == "alt" || key.type == KeyType.ENTER
                                val boxModifier = when {
                                    key.type == KeyType.SHIFT -> {
                                        Modifier
                                            .weight(key.weight)
                                            .onSizeChanged { size ->
                                                val measuredDp = with(density) { size.width.toDp() }
                                                if (shiftKeyWidthDp != measuredDp) {
                                                    shiftKeyWidthDp = measuredDp
                                                }
                                            }
                                    }
                                    isUnifiedModifier && shiftKeyWidthDp != null -> {
                                        Modifier.width(shiftKeyWidthDp!!)
                                    }
                                    key.type == KeyType.SPACE -> {
                                        Modifier.weight(1f)
                                    }
                                    else -> {
                                        Modifier.weight(key.weight)
                                    }
                                }

                                Box(modifier = boxModifier) {
                                    if (key.type == KeyType.SPACE) {
                                        SpaceKeyView(key = key, isBottomRow = isBottomRow)
                                    } else {
                                        RemappableKeyView(key = key, isBottomRow = isBottomRow)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RibbonRow(keys: List<KeyDefinition>) {
    val viewModel = LocalKeyboardViewModel.current
    val view = LocalView.current
    val isDark = isSystemInDarkTheme()
    val activeFont = viewModel.fontFamily.value

    val ribbonBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFEEEEEE)
    val ribbonTextColor = if (isDark) Color.White else Color.Black

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(KeyboardDimens.ribbonHeight),
        horizontalArrangement = Arrangement.spacedBy(KeyboardDimens.keyGap)
    ) {
        keys.forEach { key ->
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(KeyboardDimens.keyCornerRadius))
                    .pointerInput(key.id) {
                        detectTapGestures {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.playKeySound(KeyType.MODIFIER)
                            viewModel.pressKey(key)
                        }
                    },
                color = ribbonBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = key.primaryChar,
                        color = ribbonTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = activeFont
                    )
                }
            }
        }
    }
}

enum class ShiftHoldAction {
    NONE,
    TAB,
    ESC
}

@Composable
fun RemappableKeyView(key: KeyDefinition, isBottomRow: Boolean = false) {
    val viewModel = LocalKeyboardViewModel.current
    val colors = LocalKeyboardColors.current
    val keyHeight = LocalKeyHeight.current
    val isCompactKey = keyHeight < 44.dp
    val liveKey = viewModel.layoutConfig.value.rows.flatMap { it.keys }
        .find { it.id == key.id } ?: key
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    var isPressedDown by remember { mutableStateOf(false) }
    var showPopup by remember { mutableStateOf(false) }
    var selectedDirection by remember { mutableStateOf(PopupDirection.CENTER) }
    var shiftHoldAction by remember { mutableStateOf(ShiftHoldAction.NONE) }
    var popupHorizontalShiftDp by remember { mutableStateOf(0.dp) }
    var keycapCenterOffsetInCellDp by remember { mutableStateOf(0.dp) }
    var keycapWidthDp by remember { mutableStateOf(0.dp) }
    var cellTopLeftInRoot by remember { mutableStateOf(Offset.Zero) }
    val modifierBounds = LocalModifierBounds.current

    val popupTransitionProgress by animateFloatAsState(
        targetValue = if (showPopup) 1f else 0f,
        animationSpec = if (showPopup) {
            tween(durationMillis = 70, easing = FastOutSlowInEasing)
        } else {
            snap()
        },
        label = "popupTransition"
    )
    val highlightColor = colors.highlight
    val onHighlightColor = colors.onHighlight

    val isShiftActive = viewModel.shiftState.value != marcinlowercase.w.model.ShiftState.OFF
    val isSingleShifted = viewModel.shiftState.value == marcinlowercase.w.model.ShiftState.SHIFTED
    val isCtrlArmed = key.id == "ctrl" && viewModel.ctrlArmed.value
    val isAltArmed = key.id == "alt" && viewModel.altArmed.value
    val isModifierArmed = (key.type == KeyType.SHIFT && isShiftActive) || isCtrlArmed || isAltArmed

    val isLauncherMode = viewModel.isLauncherMode.value
    val launcherState = if (isLauncherMode) {
        when (liveKey.type) {
            KeyType.CHARACTER -> viewModel.resolveCharacterLauncherState(liveKey)
            KeyType.ENTER -> viewModel.resolveEnterLauncherState()
            else -> null
        }
    } else {
        null
    }
    val displayedChar = viewModel.resolveDisplayedChar(key)

    val keyBackground = when {
        isModifierArmed -> highlightColor
        isPressedDown -> colors.keyPressed
        key.type == KeyType.CHARACTER -> colors.characterKey
        key.type == KeyType.ENTER -> colors.enterKey
        else -> colors.modifierKey
    }
    val keyTextColor = when {
        isModifierArmed -> onHighlightColor
        key.type == KeyType.CHARACTER -> colors.textOnCharacter
        key.type == KeyType.ENTER -> colors.textOnEnter
        else -> colors.textOnModifier
    }

    val hintColor = colors.hint
    val popupBg = colors.popupBackground
    val unselectedPopupTextColor = colors.popupText

    val activeFont = viewModel.fontFamily.value

    val visualWidthFraction = if (key.id == "a" || key.id == "l") 0.666667f else 1f
    val visualAlignment = when (key.id) {
        "a" -> Alignment.CenterEnd
        "l" -> Alignment.CenterStart
        else -> Alignment.Center
    }

    val extraBottomPadding = if (isBottomRow) viewModel.bottomChinPaddingDp.value.dp else 0.dp
    val cellHeight = keyHeight + KeyboardDimens.rowGap + extraBottomPadding

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cellHeight)
            .zIndex(if (isPressedDown || showPopup) 10f else 0f)
            .onGloballyPositioned { coordinates ->
                cellTopLeftInRoot = coordinates.positionInRoot()
                if (key.id == "ctrl" || key.id == "alt" || key.type == KeyType.SHIFT) {
                    val modId = if (key.type == KeyType.SHIFT) "shift" else key.id
                    modifierBounds[modId] = coordinates.boundsInRoot()
                }
            }
            .pointerInput(key.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val currentKey = viewModel.getKey(key.id)

                    if (viewModel.isLauncherMode.value && (currentKey.type == KeyType.CHARACTER || currentKey.type == KeyType.ENTER)) {
                        val hasSystemMod = viewModel.ctrlArmed.value || viewModel.altArmed.value
                        if (hasSystemMod) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.playKeySound(currentKey.type)
                            isPressedDown = true
                            waitForUpOrCancellation()
                            isPressedDown = false
                            viewModel.pressKey(currentKey)
                            return@awaitEachGesture
                        }

                        val activeLauncherState = if (currentKey.type == KeyType.CHARACTER) {
                            viewModel.resolveCharacterLauncherState(currentKey)
                        } else {
                            viewModel.resolveEnterLauncherState()
                        }

                        if (activeLauncherState is LauncherKeyState.Disabled) {
                            waitForUpOrCancellation()
                            return@awaitEachGesture
                        }

                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        viewModel.playKeySound(currentKey.type)
                        isPressedDown = true
                        val up = waitForUpOrCancellation()
                        isPressedDown = false
                        if (up != null) {
                            viewModel.handleLauncherKeyTap(currentKey)
                        }
                        return@awaitEachGesture
                    }

                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    viewModel.playKeySound(currentKey.type)
                    isPressedDown = true

                    if (currentKey.type == KeyType.BACKSPACE) {
                        viewModel.pressKey(currentKey)

                        val releasedEarly = withTimeoutOrNull(350L) {
                            waitForUpOrCancellation()
                        }

                        if (releasedEarly == null) {
                            val repeatJob = coroutineScope.launch {
                                while (isActive) {
                                    delay(50L.milliseconds)
                                    val deleted = viewModel.pressKey(viewModel.getKey(key.id))
                                    if (deleted) {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        viewModel.playKeySound(KeyType.BACKSPACE)
                                    }
                                }
                            }
                            waitForUpOrCancellation()
                            repeatJob.cancel()
                        }
                        isPressedDown = false
                        return@awaitEachGesture
                    }

                    val isSwipeModifier = currentKey.id == "ctrl" || currentKey.id == "alt" || currentKey.type == KeyType.SHIFT
                    if (isSwipeModifier) {
                        val startModId = if (currentKey.type == KeyType.SHIFT) "shift" else currentKey.id
                        var currentHoverMod: String? = startModId
                        var hasMultiSwiped = false
                        var startShiftToggled = false

                        fun handleModifierMove(localPos: Offset) {
                            val rootPos = cellTopLeftInRoot + localPos
                            val hitMod = modifierBounds.entries.firstOrNull { (_, rect) ->
                                rect.contains(rootPos)
                            }?.key
                            if (hitMod != null && hitMod != currentHoverMod) {
                                if (!hasMultiSwiped && startModId == "shift" && !startShiftToggled) {
                                    viewModel.toggleModifier("shift")
                                    startShiftToggled = true
                                }
                                hasMultiSwiped = true
                                currentHoverMod = hitMod
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                viewModel.toggleModifier(hitMod)
                            }
                        }

                        if (currentKey.type == KeyType.SHIFT) {
                            var releasedEarly = false
                            withTimeoutOrNull(220L) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) {
                                        releasedEarly = true
                                        break
                                    }
                                    handleModifierMove(change.position)
                                    if (hasMultiSwiped) break
                                }
                            }

                            if (hasMultiSwiped) {
                                isPressedDown = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) break
                                    handleModifierMove(change.position)
                                }
                                return@awaitEachGesture
                            } else if (releasedEarly) {
                                isPressedDown = false
                                viewModel.pressKey(viewModel.getKey(key.id))
                                return@awaitEachGesture
                            } else {
                                isPressedDown = false
                                val activeKey = viewModel.getKey(key.id)
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                shiftHoldAction = ShiftHoldAction.TAB
                                viewModel.activePopupKeyId.value = activeKey.id
                                showPopup = true

                                val startY = down.position.y
                                val verticalThresholdPx = with(density) { 26.dp.toPx() }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (change.pressed) {
                                        val deltaY = change.position.y - startY
                                        val newAction = if (deltaY > verticalThresholdPx) {
                                            ShiftHoldAction.ESC
                                        } else {
                                            ShiftHoldAction.TAB
                                        }
                                        if (newAction != shiftHoldAction) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            shiftHoldAction = newAction
                                        }
                                    } else {
                                        viewModel.activePopupKeyId.value = null
                                        val wasShifted = viewModel.shiftState.value == marcinlowercase.w.model.ShiftState.SHIFTED
                                        when (shiftHoldAction) {
                                            ShiftHoldAction.TAB,
                                            ShiftHoldAction.NONE -> viewModel.pressKey(KeyDefinition("tab", "TAB", type = KeyType.MODIFIER))
                                            ShiftHoldAction.ESC -> viewModel.pressKey(KeyDefinition("esc", "ESC", type = KeyType.MODIFIER))
                                        }
                                        if (wasShifted) {
                                            viewModel.shiftState.value = marcinlowercase.w.model.ShiftState.OFF
                                        }
                                        showPopup = false
                                        break
                                    }
                                }
                                return@awaitEachGesture
                            }
                        } else {
                            viewModel.toggleModifier(startModId)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) break
                                handleModifierMove(change.position)
                            }
                            isPressedDown = false
                            return@awaitEachGesture
                        }
                    }

                    var fingerReleasedEarly = false
                    withTimeoutOrNull(220L) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                fingerReleasedEarly = true
                                break
                            }
                        }
                    }

                    if (fingerReleasedEarly) {
                        isPressedDown = false
                        viewModel.pressKey(viewModel.getKey(key.id))
                    } else {
                        isPressedDown = false
                        val activeKey = viewModel.getKey(key.id)
                        val sec = when {
                                activeKey.secondaries?.hasOptions() == true -> activeKey.secondaries
                                activeKey.popups.isNotEmpty() -> when (activeKey.popups.size) {
                                    1 -> SecondaryBindings(center = activeKey.popups[0])
                                    2 -> SecondaryBindings(center = activeKey.popups[0], right = activeKey.popups[1])
                                    3 -> SecondaryBindings(center = activeKey.popups[0], top = activeKey.popups[1], right = activeKey.popups[2])
                                    4 -> SecondaryBindings(center = activeKey.popups[0], top = activeKey.popups[1], right = activeKey.popups[2], bottom = activeKey.popups[3])
                                    else -> SecondaryBindings(center = activeKey.popups[0], top = activeKey.popups[1], right = activeKey.popups[2], bottom = activeKey.popups[3], left = activeKey.popups[4])
                                }
                                else -> null
                            }

                            if (sec?.hasOptions() == true) {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                selectedDirection = PopupDirection.CENTER
                                viewModel.activePopupKeyId.value = activeKey.id
                                showPopup = true

                                val startX = down.position.x
                                val startY = down.position.y
                                val swipeThresholdPx = with(density) { 22.dp.toPx() }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (change.pressed) {
                                        val deltaX = change.position.x - startX
                                        val deltaY = change.position.y - startY
                                        val absX = kotlin.math.abs(deltaX)
                                        val absY = kotlin.math.abs(deltaY)

                                        val isRightEdgeKey = activeKey.id in listOf("0", "p", "l")
                                        val canSwipeRight = sec.right != null && !isRightEdgeKey

                                        val newDir = when {
                                            absX < swipeThresholdPx && absY < swipeThresholdPx -> PopupDirection.CENTER
                                            absY >= absX -> if (deltaY < 0 && sec.top != null) PopupDirection.TOP else if (deltaY > 0 && sec.bottom != null) PopupDirection.BOTTOM else PopupDirection.CENTER
                                            else -> if (deltaX < 0 && sec.left != null) PopupDirection.LEFT else if (deltaX > 0 && canSwipeRight) PopupDirection.RIGHT else PopupDirection.CENTER
                                        }

                                        if (newDir != selectedDirection) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            selectedDirection = newDir
                                        }
                                    } else {
                                        viewModel.activePopupKeyId.value = null
                                        viewModel.commitSecondary(activeKey.id, selectedDirection)
                                        showPopup = false
                                        break
                                    }
                                }
                            } else {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) break
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(visualWidthFraction)
                .fillMaxHeight()
                .align(visualAlignment)
                .graphicsLayer {
                    val activeId = viewModel.activePopupKeyId.value
                    alpha = if (activeId != null && activeId != key.id) 0.35f else 1f
                }
                .padding(
                    start = KeyboardDimens.keyGap / 2,
                    end = KeyboardDimens.keyGap / 2,
                    top = KeyboardDimens.rowGap / 2,
                    bottom = (KeyboardDimens.rowGap / 2) + extraBottomPadding
                )
                .onGloballyPositioned { coordinates ->
                    val rootWidth = coordinates.findRootCoordinates().size.width.toFloat()
                    val keyCenterInRoot = coordinates.positionInRoot().x + (coordinates.size.width / 2f)
                    val measuredKeyWidth = with(density) { coordinates.size.width.toDp() }
                    if (keycapWidthDp != measuredKeyWidth) {
                        keycapWidthDp = measuredKeyWidth
                    }

                    val parentCoords = coordinates.parentLayoutCoordinates
                    if (parentCoords != null) {
                        val cellCenterInRoot = parentCoords.positionInRoot().x + (parentCoords.size.width / 2f)
                        val offsetPx = keyCenterInRoot - cellCenterInRoot
                        val offsetDp = with(density) { offsetPx.toDp() }
                        if (keycapCenterOffsetInCellDp != offsetDp) {
                            keycapCenterOffsetInCellDp = offsetDp
                        }
                    }

                    val leftBoundaryPx = keyCenterInRoot - with(density) { 30.dp.toPx() }
                    val rightBoundaryPx = keyCenterInRoot + with(density) { 30.dp.toPx() }

                    val shiftPx = when {
                        leftBoundaryPx < 0f -> -leftBoundaryPx
                        rightBoundaryPx > rootWidth -> rootWidth - rightBoundaryPx
                        else -> 0f
                    }

                    val shiftDp = with(density) { shiftPx.toDp() }
                    if (popupHorizontalShiftDp != shiftDp) {
                        popupHorizontalShiftDp = shiftDp
                    }
                }
                .clip(RoundedCornerShape(KeyboardDimens.keyCornerRadius))
                .background(keyBackground)
        ) {
            if (!isLauncherMode) {
                val effectiveHint = liveKey.secondaries?.getDisplay(PopupDirection.CENTER) ?: liveKey.hint
                if (effectiveHint != null) {
                    if (isSvgOrPath(effectiveHint)) {
                        SvgPathIcon(
                            raw = effectiveHint,
                            tint = hintColor,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 3.dp, end = 4.dp)
                                .size(if (isCompactKey) 9.dp else 11.dp)
                        )
                    } else {
                        Text(
                            text = effectiveHint,
                            color = hintColor,
                            fontSize = if (isCompactKey) 9.sp else 11.sp,
                            fontFamily = activeFont,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 4.dp)
                        )
                    }
                }
            }

            if (launcherState is LauncherKeyState.Disabled) {
                return@Box
            }

            if (launcherState is LauncherKeyState.SingleApp) {
                val iconBitmap = launcherState.app.icon
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = launcherState.app.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (isCompactKey) 24.dp else 32.dp)
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(6.dp))
                    )
                } else {
                    Text(
                        text = launcherState.app.label.take(1),
                        color = keyTextColor,
                        fontSize = if (isCompactKey) 17.sp else 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = activeFont,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                return@Box
            }

            val rawVisualLabel = when (liveKey.type) {
                KeyType.SHIFT -> when (viewModel.shiftState.value) {
                    marcinlowercase.w.model.ShiftState.OFF -> liveKey.displayLabel ?: displayedChar
                    marcinlowercase.w.model.ShiftState.SHIFTED -> liveKey.shiftOnDisplay ?: liveKey.displayLabel ?: displayedChar
                    marcinlowercase.w.model.ShiftState.CAPS_LOCK -> liveKey.capsLockDisplay ?: liveKey.displayLabel ?: displayedChar
                }
                KeyType.BACKSPACE -> if (isSingleShifted) {
                    liveKey.deleteDisplay ?: liveKey.displayLabel ?: displayedChar
                } else {
                    liveKey.displayLabel ?: displayedChar
                }
                KeyType.MODIFIER -> {
                    val base = liveKey.displayLabel ?: displayedChar
                    val isUpperMod = isShiftActive ||
                        (liveKey.id == "ctrl" && viewModel.ctrlShiftArmed.value) ||
                        (liveKey.id == "alt" && viewModel.altShiftArmed.value)
                    if (!isSvgOrPath(base) && isUpperMod && base.all { it.isLetter() }) {
                        base.uppercase()
                    } else {
                        base
                    }
                }
                KeyType.CHARACTER -> {
                    val isNumberKey = liveKey.primaryChar.isNotEmpty() && liveKey.primaryChar.all { it.isDigit() }
                    if (isSingleShifted && isNumberKey && !liveKey.shiftPrimaryChar.isNullOrEmpty()) {
                        liveKey.shiftDisplayLabel ?: liveKey.shiftPrimaryChar
                    } else {
                        liveKey.displayLabel ?: displayedChar
                    }
                }
                else -> liveKey.displayLabel ?: displayedChar
            }

            if (isSvgOrPath(rawVisualLabel)) {
                val iconSize = if (liveKey.type == KeyType.CHARACTER) {
                    if (isCompactKey) 17.dp else 20.dp
                } else {
                    if (isCompactKey) 18.dp else 22.dp
                }
                SvgPathIcon(
                    raw = rawVisualLabel,
                    tint = keyTextColor,
                    modifier = Modifier
                        .size(iconSize)
                        .align(Alignment.Center)
                )
            } else {
                val labelFontSize = if (liveKey.type == KeyType.MODIFIER) {
                    if (isCompactKey) 11.sp else 13.sp
                } else if (isCompactKey) {
                    when (rawVisualLabel.length) {
                        0, 1 -> 17.sp
                        2 -> 13.sp
                        3 -> 11.sp
                        else -> 10.sp
                    }
                } else {
                    when (rawVisualLabel.length) {
                        0, 1 -> 20.sp
                        2 -> 15.sp
                        3 -> 13.sp
                        else -> 11.sp
                    }
                }

                Text(
                    text = rawVisualLabel,
                    color = keyTextColor,
                    fontSize = labelFontSize,
                    fontWeight = if (liveKey.type == KeyType.MODIFIER) FontWeight.SemiBold else FontWeight.Medium,
                    fontFamily = activeFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        val slotWidth = if (keycapWidthDp > 0.dp) keycapWidthDp else (keyHeight * 0.65f)
        val slotHeight = keyHeight
        val primaryPopupMargin = KeyboardDimens.rowGap
        val primaryPopupWidth = slotWidth + (primaryPopupMargin * 2)
        val primaryPopupHeight = slotHeight + (primaryPopupMargin * 2)

        if (!isLauncherMode && key.type == KeyType.CHARACTER) {
            val previewPlacementY = -(KeyboardDimens.rowGap + slotHeight + primaryPopupMargin)

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = keycapCenterOffsetInCellDp, y = previewPlacementY)
                    .requiredWidth(primaryPopupWidth)
                    .requiredHeight(primaryPopupHeight)
                    .graphicsLayer {
                        val previewAlpha = if (isPressedDown && !showPopup) {
                            1f
                        } else if (showPopup) {
                            1f - popupTransitionProgress
                        } else {
                            0f
                        }
                        alpha = previewAlpha
                    }
                    .background(highlightColor, RoundedCornerShape(KeyboardDimens.keyCornerRadius))
                    .border(0.5.dp, highlightColor, RoundedCornerShape(KeyboardDimens.keyCornerRadius))
                    .padding(primaryPopupMargin),
                contentAlignment = Alignment.Center
            ) {
                val isNumberKey = liveKey.primaryChar.isNotEmpty() && liveKey.primaryChar.all { it.isDigit() }
                val previewLabel = if (isSingleShifted && isNumberKey && !liveKey.shiftPrimaryChar.isNullOrEmpty()) {
                    liveKey.shiftDisplayLabel ?: liveKey.shiftPrimaryChar
                } else {
                    liveKey.displayLabel ?: displayedChar
                }
                val previewFontSize = when (previewLabel.length) {
                    0, 1 -> 26.sp
                    2 -> 20.sp
                    3 -> 16.sp
                    else -> 13.sp
                }

                if (isSvgOrPath(previewLabel)) {
                    SvgPathIcon(
                        raw = previewLabel,
                        tint = onHighlightColor,
                        modifier = Modifier.size(26.dp)
                    )
                } else {
                    Text(
                        text = previewLabel,
                        fontSize = previewFontSize,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = activeFont,
                        color = onHighlightColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showPopup) {
            if (key.type == KeyType.SHIFT) {
                val shiftRowCount = 2
                val popupMargin = KeyboardDimens.rowGap
                val shiftPopupHeight = (slotHeight * shiftRowCount) + (KeyboardDimens.rowGap * (shiftRowCount - 1)) + (popupMargin * 2)
                val shiftPopupWidth = slotWidth + (popupMargin * 2)
                val shiftPlacementY = -(slotHeight * 1.5f + KeyboardDimens.rowGap * 1.5f + popupMargin)

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = keycapCenterOffsetInCellDp, y = shiftPlacementY)
                        .wrapContentSize(unbounded = true)
                        .requiredWidth(shiftPopupWidth)
                        .requiredHeight(shiftPopupHeight)
                        .graphicsLayer {
                            alpha = popupTransitionProgress
                            scaleX = 0.88f + (0.12f * popupTransitionProgress)
                            scaleY = 0.88f + (0.12f * popupTransitionProgress)
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        }
                        .background(popupBg, RoundedCornerShape(KeyboardDimens.keyCornerRadius))
                        .padding(popupMargin)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(KeyboardDimens.rowGap)
                    ) {
                        val isShiftMode = viewModel.shiftState.value != marcinlowercase.w.model.ShiftState.OFF
                        val rawTab = liveKey.tabDisplay ?: "tab"
                        val rawEsc = liveKey.escDisplay ?: "esc"

                        val shiftOptions = listOf(
                            ShiftHoldAction.TAB,
                            ShiftHoldAction.ESC
                        )

                        shiftOptions.forEach { action ->
                            val isSelected = shiftHoldAction == action
                            val itemColor = if (isSelected) onHighlightColor else unselectedPopupTextColor
                            val optionRaw = if (action == ShiftHoldAction.TAB) rawTab else rawEsc

                            Box(
                                modifier = Modifier
                                    .requiredWidth(slotWidth)
                                    .requiredHeight(slotHeight)
                                    .background(
                                        if (isSelected) highlightColor else Color.Transparent,
                                        RoundedCornerShape(KeyboardDimens.keyCornerRadius - KeyboardDimens.keyGap)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSvgOrPath(optionRaw)) {
                                    SvgPathIcon(
                                        raw = optionRaw,
                                        tint = itemColor,
                                        modifier = Modifier.size(if (isCompactKey) 18.dp else 22.dp)
                                    )
                                } else {
                                    val optionText = if (isShiftMode && optionRaw.all { it.isLetter() }) {
                                        optionRaw.uppercase()
                                    } else {
                                        optionRaw
                                    }
                                    val optionFontSize = when (optionText.length) {
                                        0, 1 -> 20.sp
                                        2 -> 16.sp
                                        3 -> 15.sp
                                        else -> 12.sp
                                    }
                                    Text(
                                        text = optionText,
                                        color = itemColor,
                                        fontSize = optionFontSize,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = activeFont,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val sec = when {
                    key.secondaries?.hasOptions() == true -> key.secondaries
                    key.popups.isNotEmpty() -> when (key.popups.size) {
                        1 -> SecondaryBindings(center = key.popups[0])
                        2 -> SecondaryBindings(center = key.popups[0], right = key.popups[1])
                        3 -> SecondaryBindings(center = key.popups[0], top = key.popups[1], right = key.popups[2])
                        4 -> SecondaryBindings(center = key.popups[0], top = key.popups[1], right = key.popups[2], bottom = key.popups[3])
                        else -> SecondaryBindings(center = key.popups[0], top = key.popups[1], right = key.popups[2], bottom = key.popups[3], left = key.popups[4])
                    }
                    else -> null
                }

                if (sec?.hasOptions() == true) {
                    val hasTop = sec.top != null
                    val hasBottom = sec.bottom != null
                    val hasLeft = sec.left != null
                    val hasRight = sec.right != null

                    val rowCount = (if (hasTop) 1 else 0) + 1 + (if (hasBottom) 1 else 0)
                    val colCount = (if (hasLeft) 1 else 0) + 1 + (if (hasRight) 1 else 0)
                    val popupMargin = KeyboardDimens.rowGap
                    val popupHeight = (slotHeight * rowCount) + (KeyboardDimens.rowGap * (rowCount - 1)) + (popupMargin * 2)
                    val popupWidth = (slotWidth * colCount) + (KeyboardDimens.keyGap * (colCount - 1)) + (popupMargin * 2)

                    val xOffset = when {
                        !hasLeft && hasRight -> (slotWidth + KeyboardDimens.keyGap) / 2
                        hasLeft && !hasRight -> -((slotWidth + KeyboardDimens.keyGap) / 2)
                        else -> 0.dp
                    }

                    val popupPlacementY = when (rowCount) {
                        3 -> -(slotHeight * 2 + KeyboardDimens.rowGap * 2 + popupMargin)
                        2 -> -(slotHeight * 1.5f + KeyboardDimens.rowGap * 1.5f + popupMargin)
                        1 -> -(KeyboardDimens.rowGap + slotHeight + popupMargin)
                        else -> 0.dp
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(
                                x = keycapCenterOffsetInCellDp + xOffset,
                                y = popupPlacementY
                            )
                            .wrapContentSize(unbounded = true)
                            .requiredWidth(popupWidth)
                            .requiredHeight(popupHeight)
                            .graphicsLayer {
                                alpha = popupTransitionProgress
                                scaleX = 0.88f + (0.12f * popupTransitionProgress)
                                scaleY = 0.88f + (0.12f * popupTransitionProgress)
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                            .background(popupBg, RoundedCornerShape(KeyboardDimens.keyCornerRadius))
                            .padding(popupMargin)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(KeyboardDimens.rowGap)
                        ) {
                            if (hasTop) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(KeyboardDimens.keyGap)
                                ) {
                                    if (hasLeft) Spacer(modifier = Modifier.requiredWidth(slotWidth).requiredHeight(slotHeight))

                                    val isSelected = selectedDirection == PopupDirection.TOP
                                    Box(
                                        modifier = Modifier
                                            .requiredWidth(slotWidth)
                                            .requiredHeight(slotHeight)
                                            .background(
                                                if (isSelected) highlightColor else Color.Transparent,
                                                RoundedCornerShape(KeyboardDimens.keyCornerRadius - KeyboardDimens.keyGap)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val topDisplay = sec.getDisplay(PopupDirection.TOP) ?: ""
                                        val topFontSize = when (topDisplay.length) {
                                            0, 1 -> 22.sp
                                            2 -> 16.sp
                                            3 -> 13.sp
                                            else -> 11.sp
                                        }

                                        if (isSvgOrPath(topDisplay)) {
                                            SvgPathIcon(
                                                raw = topDisplay,
                                                tint = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Text(
                                                text = topDisplay,
                                                color = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                fontSize = topFontSize,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = activeFont,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (hasRight) Spacer(modifier = Modifier.requiredWidth(slotWidth).requiredHeight(slotHeight))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(KeyboardDimens.keyGap)
                            ) {
                                if (hasLeft) {
                                    val isSelected = selectedDirection == PopupDirection.LEFT
                                    Box(
                                        modifier = Modifier
                                            .requiredWidth(slotWidth)
                                            .requiredHeight(slotHeight)
                                            .background(
                                                if (isSelected) highlightColor else Color.Transparent,
                                                RoundedCornerShape(KeyboardDimens.keyCornerRadius - KeyboardDimens.keyGap)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val leftDisplay = sec.getDisplay(PopupDirection.LEFT) ?: ""
                                        val leftFontSize = when (leftDisplay.length) {
                                            0, 1 -> 22.sp
                                            2 -> 16.sp
                                            3 -> 13.sp
                                            else -> 11.sp
                                        }

                                        if (isSvgOrPath(leftDisplay)) {
                                            SvgPathIcon(
                                                raw = leftDisplay,
                                                tint = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Text(
                                                text = leftDisplay,
                                                color = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                fontSize = leftFontSize,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = activeFont,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                val isCenterSelected = selectedDirection == PopupDirection.CENTER
                                Box(
                                    modifier = Modifier
                                        .requiredWidth(slotWidth)
                                        .requiredHeight(slotHeight)
                                        .background(
                                            if (isCenterSelected) highlightColor else Color.Transparent,
                                            RoundedCornerShape(KeyboardDimens.keyCornerRadius - KeyboardDimens.keyGap)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val centerDisplay = sec.getDisplay(PopupDirection.CENTER) ?: ""
                                    val centerFontSize = when (centerDisplay.length) {
                                        0, 1 -> 22.sp
                                        2 -> 16.sp
                                        3 -> 13.sp
                                        else -> 11.sp
                                    }

                                    if (isSvgOrPath(centerDisplay)) {
                                        SvgPathIcon(
                                            raw = centerDisplay,
                                            tint = if (isCenterSelected) onHighlightColor else unselectedPopupTextColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Text(
                                            text = centerDisplay,
                                            color = if (isCenterSelected) onHighlightColor else unselectedPopupTextColor,
                                            fontSize = centerFontSize,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = activeFont,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (hasRight) {
                                    val isSelected = selectedDirection == PopupDirection.RIGHT
                                    Box(
                                        modifier = Modifier
                                            .requiredWidth(slotWidth)
                                            .requiredHeight(slotHeight)
                                            .background(
                                                if (isSelected) highlightColor else Color.Transparent,
                                                RoundedCornerShape(KeyboardDimens.keyCornerRadius - KeyboardDimens.keyGap)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val rightDisplay = sec.getDisplay(PopupDirection.RIGHT) ?: ""
                                        val rightFontSize = when (rightDisplay.length) {
                                            0, 1 -> 22.sp
                                            2 -> 16.sp
                                            3 -> 13.sp
                                            else -> 11.sp
                                        }

                                        if (isSvgOrPath(rightDisplay)) {
                                            SvgPathIcon(
                                                raw = rightDisplay,
                                                tint = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Text(
                                                text = rightDisplay,
                                                color = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                fontSize = rightFontSize,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = activeFont,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (hasBottom) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(KeyboardDimens.keyGap)
                                ) {
                                    if (hasLeft) Spacer(modifier = Modifier.requiredWidth(slotWidth).requiredHeight(slotHeight))

                                    val isSelected = selectedDirection == PopupDirection.BOTTOM
                                    Box(
                                        modifier = Modifier
                                            .requiredWidth(slotWidth)
                                            .requiredHeight(slotHeight)
                                            .background(
                                                if (isSelected) highlightColor else Color.Transparent,
                                                RoundedCornerShape(KeyboardDimens.keyCornerRadius - KeyboardDimens.keyGap)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val bottomDisplay = sec.getDisplay(PopupDirection.BOTTOM) ?: ""
                                        val bottomFontSize = when (bottomDisplay.length) {
                                            0, 1 -> 22.sp
                                            2 -> 16.sp
                                            3 -> 13.sp
                                            else -> 11.sp
                                        }

                                        if (isSvgOrPath(bottomDisplay)) {
                                            SvgPathIcon(
                                                raw = bottomDisplay,
                                                tint = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Text(
                                                text = bottomDisplay,
                                                color = if (isSelected) onHighlightColor else unselectedPopupTextColor,
                                                fontSize = bottomFontSize,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = activeFont,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (hasRight) Spacer(modifier = Modifier.requiredWidth(slotWidth).requiredHeight(slotHeight))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpaceKeyView(key: KeyDefinition, isBottomRow: Boolean = false) {
    val viewModel = LocalKeyboardViewModel.current
    val colors = LocalKeyboardColors.current
    val keyHeight = LocalKeyHeight.current
    val isCompactKey = keyHeight < 44.dp
    val liveKey = viewModel.layoutConfig.value.rows.flatMap { it.keys }
        .find { it.id == key.id } ?: key
    val view = LocalView.current
    var isPressedDown by remember { mutableStateOf(false) }
    val isShiftOn = viewModel.shiftState.value != marcinlowercase.w.model.ShiftState.OFF

    val isLauncherMode = viewModel.isLauncherMode.value
    val spaceLauncherState = if (isLauncherMode) viewModel.resolveSpaceLauncherState() else null
    val extraBottomPadding = if (isBottomRow) viewModel.bottomChinPaddingDp.value.dp else 0.dp
    val spaceBg = if (isPressedDown) colors.keyPressed else colors.spaceKey
    val spaceTextColor = colors.textOnCharacter
    val cellHeight = keyHeight + KeyboardDimens.rowGap + extraBottomPadding
    val langKey = when (viewModel.vietnameseMode.value) {
        marcinlowercase.w.model.VietnameseMode.TELEX -> "telex"
        marcinlowercase.w.model.VietnameseMode.VNI -> "vni"
        marcinlowercase.w.model.VietnameseMode.OFF -> "en"
    }
    val defaultLangText = when (viewModel.vietnameseMode.value) {
        marcinlowercase.w.model.VietnameseMode.TELEX -> "telex"
        marcinlowercase.w.model.VietnameseMode.VNI -> "vni"
        marcinlowercase.w.model.VietnameseMode.OFF -> "space"
    }
    val rawSpaceCustom = liveKey.languageDisplays[langKey]
        ?: (if (langKey == "en") liveKey.displayLabel else null)
        ?: defaultLangText
    val spaceLabel = if (!isSvgOrPath(rawSpaceCustom) && isShiftOn && rawSpaceCustom.all { it.isLetter() }) {
        rawSpaceCustom.uppercase()
    } else {
        rawSpaceCustom
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cellHeight)
            .pointerInput(key.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)

                    if (viewModel.isLauncherMode.value) {
                        val hasSystemMod = viewModel.ctrlArmed.value || viewModel.altArmed.value
                        if (hasSystemMod) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.playKeySound(KeyType.SPACE)
                            isPressedDown = true
                            waitForUpOrCancellation()
                            isPressedDown = false
                            viewModel.pressKey(key)
                            return@awaitEachGesture
                        }

                        val activeState = viewModel.resolveSpaceLauncherState()
                        if (activeState is LauncherKeyState.Disabled) {
                            waitForUpOrCancellation()
                            return@awaitEachGesture
                        }

                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        viewModel.playKeySound(KeyType.SPACE)
                        isPressedDown = true
                        val up = waitForUpOrCancellation()
                        isPressedDown = false
                        if (up != null) {
                            viewModel.handleLauncherKeyTap(key)
                        }
                        return@awaitEachGesture
                    }

                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    viewModel.playKeySound(KeyType.SPACE)
                    isPressedDown = true

                    var accumulatedDrag = 0f
                    val stepThreshold = 30f
                    var hasGlided = false

                    val releasedEarly = withTimeoutOrNull(200L) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                return@withTimeoutOrNull true
                            }
                        }
                        false
                    }

                    if (releasedEarly == true) {
                        viewModel.pressKey(key)
                    } else {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break

                            if (!change.pressed) {
                                if (hasGlided) {
                                    viewModel.onGlideEnd()
                                }
                                break
                            } else {
                                val dragX = change.position.x - change.previousPosition.x
                                accumulatedDrag += dragX

                                if (kotlin.math.abs(accumulatedDrag) >= stepThreshold) {
                                    hasGlided = true
                                    val steps = (accumulatedDrag / stepThreshold).toInt()
                                    if (steps != 0) {
                                        val moved = viewModel.glideCursor(steps)
                                        if (moved) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        accumulatedDrag -= steps * stepThreshold
                                    }
                                }
                            }
                        }
                    }
                    isPressedDown = false
                }
            }
            .graphicsLayer {
                alpha = if (viewModel.activePopupKeyId.value != null) 0.35f else 1f
            }
            .padding(
                start = KeyboardDimens.keyGap / 2,
                end = KeyboardDimens.keyGap / 2,
                top = KeyboardDimens.rowGap / 2,
                bottom = (KeyboardDimens.rowGap / 2) + extraBottomPadding
            )
            .clip(RoundedCornerShape(KeyboardDimens.keyCornerRadius))
            .background(spaceBg)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when (spaceLauncherState) {
                LauncherKeyState.Disabled -> {}
                is LauncherKeyState.SingleApp -> {
                    val iconBitmap = spaceLauncherState.app.icon
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = spaceLauncherState.app.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(if (isCompactKey) 24.dp else 32.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Text(
                            text = spaceLauncherState.app.label.take(1),
                            color = spaceTextColor,
                            fontSize = 12.sp,
                            fontFamily = viewModel.fontFamily.value
                        )
                    }
                }
                else -> {
                    if (isSvgOrPath(spaceLabel)) {
                        SvgPathIcon(
                            raw = spaceLabel,
                            tint = spaceTextColor,
                            modifier = Modifier.size(if (isCompactKey) 17.dp else 20.dp)
                        )
                    } else {
                        Text(
                            text = spaceLabel,
                            color = spaceTextColor,
                            fontSize = 12.sp,
                            fontFamily = viewModel.fontFamily.value,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}