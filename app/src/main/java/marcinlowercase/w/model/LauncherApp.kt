package marcinlowercase.w.model

import androidx.compose.ui.graphics.ImageBitmap

data class LauncherApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val normalizedLabel: String,
    val icon: ImageBitmap?
)

sealed interface LauncherKeyState {
    data object Disabled : LauncherKeyState
    data object Continue : LauncherKeyState
    data class SingleApp(
        val app: LauncherApp,
        val variants: List<LauncherApp>
    ) : LauncherKeyState
}
