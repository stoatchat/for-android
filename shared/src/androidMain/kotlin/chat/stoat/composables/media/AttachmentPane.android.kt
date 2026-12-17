package chat.stoat.composables.media

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.content.res.Configuration
import android.os.Build
import android.os.ext.SdkExtensions
import android.view.SurfaceView
import android.view.View
import android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo
import android.widget.photopicker.EmbeddedPhotoPickerProviderFactory
import android.widget.photopicker.EmbeddedPhotoPickerSession
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.photopicker.compose.EmbeddedPhotoPickerState
import androidx.photopicker.compose.ExperimentalPhotoPickerComposeApi
import androidx.photopicker.compose.rememberEmbeddedPhotoPickerState
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import chat.stoat.core.model.settings.Theme
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.distinctUntilChanged

private const val EMBEDDED_PICKER_MIN_EXTENSION = 15

actual fun embeddedMediaPickerSupported(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >=
            EMBEDDED_PICKER_MIN_EXTENSION

@SuppressLint("NewApi")
@OptIn(ExperimentalPhotoPickerComposeApi::class)
@Composable
actual fun EmbeddedMediaPicker(
    expanded: Boolean,
    alpha: () -> Float,
    selected: Set<String>,
    onPicked: (PlatformFile, String) -> Unit,
    onUnpicked: (String) -> Unit,
    onSelectionComplete: () -> Unit,
    modifier: Modifier,
) {
    if (!embeddedMediaPickerSupported()) return

    val initialSelection = remember {
        selected.map { it.toUri() }
            .filter { it.scheme == ContentResolver.SCHEME_CONTENT }
            .toSet()
    }
    val state = rememberEmbeddedPhotoPickerState(
        initialExpandedValue = expanded,
        initialMediaSelection = initialSelection,
        onUriPermissionGranted = { uris ->
            uris.forEach {
                onPicked(
                    PlatformFile(it),
                    it.toString()
                )
            }
        },
        onUriPermissionRevoked = { uris -> uris.forEach { onUnpicked(it.toString()) } },
        onSelectionComplete = onSelectionComplete,
    )

    LaunchedEffect(state, expanded) {
        state.isExpanded = expanded
    }

    LaunchedEffect(state, selected) {
        val stale = state.selectedMedia.filter { it.toString() !in selected }
        // Throws until the session is open; the initial selection covers that window
        if (stale.isNotEmpty()) runCatching { state.deselectUris(stale) }
    }

    val dark = LocalThemeIsDark.current
    // The picker already follows the system's dynamic colours
    val accent = MaterialTheme.colorScheme.primary
        .takeUnless { LoadedSettings.themeFor(isSystemInDarkTheme()) == Theme.M3Dynamic }
    val featureInfo = remember(accent, dark) {
        EmbeddedPhotoPickerFeatureInfo.Builder()
            .apply {
                // The picker rejects accents outside this luminance range
                if (accent != null && accent.luminance() in 0.05f..0.9f) {
                    setAccentColor(accent.toArgb().toLong() and 0xFFFFFFFFL)
                }
                setThemeNightMode(
                    if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                )
            }
            .build()
    }

    EmbeddedPhotoPickerSurface(
        state = state,
        featureInfo = featureInfo,
        alpha = alpha,
        modifier = modifier,
    )
}

/**
 * The library's `EmbeddedPhotoPicker`, but holding on to its [SurfaceView]. The picker's surface
 * is composited by the system on top of the window, so Compose alpha never reaches it. A z-above
 * SurfaceView applies its own View alpha to its surface and the embedded picker within, so we
 * set that to fade it out with the rest of the screen.
 */
@SuppressLint("NewApi")
@OptIn(ExperimentalPhotoPickerComposeApi::class)
@Composable
private fun EmbeddedPhotoPickerSurface(
    state: EmbeddedPhotoPickerState,
    featureInfo: EmbeddedPhotoPickerFeatureInfo,
    alpha: () -> Float,
    modifier: Modifier,
) {
    var openedSession by remember { mutableStateOf<EmbeddedPhotoPickerSession?>(null) }
    var surfaceView by remember { mutableStateOf<SurfaceView?>(null) }
    val currentAlpha by rememberUpdatedState(alpha)

    AndroidView(
        modifier = modifier.onSizeChanged { state.notifyResized(it) },
        factory = { context ->
            SurfaceView(context).apply {
                // Draw above the window so nothing in the app can cover the picker
                setZOrderOnTop(true)
                addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    @Suppress("DEPRECATION") // What the library itself uses
                    override fun onViewAttachedToWindow(view: View) {
                        state.surfaceHostToken = hostToken
                    }

                    override fun onViewDetachedFromWindow(view: View) {
                        state.surfaceHostToken = null
                    }
                })
                surfaceView = this
            }
        },
        update = { view -> openedSession?.surfacePackage?.let { view.setChildSurfacePackage(it) } },
    )

    LaunchedEffect(surfaceView) {
        val view = surfaceView ?: return@LaunchedEffect
        snapshotFlow { currentAlpha().coerceIn(0f, 1f) }
            .distinctUntilChanged()
            .collect { view.alpha = it }
    }

    val context = LocalContext.current
    val provider =
        remember { EmbeddedPhotoPickerProviderFactory.create(context.applicationContext) }
    if (state.isReadyToRunSession) {
        LaunchedEffect(state, provider) {
            state.runSession(
                provider = provider,
                featureInfo = featureInfo,
                onReceiveSession = { openedSession = it },
            )
        }
    }
}
