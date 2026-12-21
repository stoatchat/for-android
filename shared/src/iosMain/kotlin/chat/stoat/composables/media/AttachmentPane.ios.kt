package chat.stoat.composables.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitViewController
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSItemProvider
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Photos.PHPhotoLibrary
import platform.PhotosUI.PHPickerCapabilitiesSearch
import platform.PhotosUI.PHPickerCapabilitiesSelectionActions
import platform.PhotosUI.PHPickerCapabilitiesStagingArea
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerConfigurationSelectionContinuousAndOrdered
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerUpdateConfiguration
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.NSDirectionalRectEdgeAll
import platform.UIKit.NSDirectionalRectEdgeNone
import platform.UIKit.UIUserInterfaceStyle
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeMovie
import platform.UniformTypeIdentifiers.loadFileRepresentationForContentType
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual fun embeddedMediaPickerSupported(): Boolean = true

/**
 * Apple's photo picker. It runs outside the app, so it needs no photo permission. It keeps its
 * own touches to scroll at any height, so the pane is resized from the composer and buttons.
 *
 * iOS ignores taps on it if anything is drawn over it, even something see-through like Compose's
 * canvas. So it goes on top of the canvas, and fades itself out using [alpha].
 */
@OptIn(ExperimentalComposeUiApi::class)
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
    val picker = remember { EmbeddedPicker(selected, expanded) }
    SideEffect {
        picker.onPicked = onPicked
        picker.onUnpicked = onUnpicked
    }
    LaunchedEffect(selected) { picker.keepOnly(selected) }
    LaunchedEffect(expanded) { picker.showBars(expanded) }

    val currentAlpha by rememberUpdatedState(alpha)
    LaunchedEffect(picker) {
        snapshotFlow { currentAlpha().coerceIn(0f, 1f) }
            .collect { picker.controller.view.alpha = it.toDouble() }
    }

    val dark = LocalThemeIsDark.current
    UIKitViewController(
        factory = { picker.controller },
        modifier = modifier,
        update = {
            it.overrideUserInterfaceStyle = if (dark) {
                UIUserInterfaceStyle.UIUserInterfaceStyleDark
            } else {
                UIUserInterfaceStyle.UIUserInterfaceStyleLight
            }
        },
        properties = UIKitInteropProperties(
            interactionMode = UIKitInteropInteractionMode.NonCooperative,
            isNativeAccessibilityEnabled = true,
            placedAsOverlay = true,
        ),
    )
}

private class EmbeddedPicker(
    initial: Set<String>,
    private var barsShown: Boolean,
) : NSObject(), PHPickerViewControllerDelegateProtocol {
    var onPicked: (PlatformFile, String) -> Unit = { _, _ -> }
    var onUnpicked: (String) -> Unit = {}

    /** What's ticked in the picker. */
    private var ticked = initial

    /** Ticked, but still loading (maybe from iCloud), so the host doesn't have them yet. */
    private val loading = mutableSetOf<String>()

    // Going through the photo library is what gives picks an identifier
    val controller = PHPickerViewController(
        PHPickerConfiguration(PHPhotoLibrary.sharedPhotoLibrary()).apply {
            filter = PHPickerFilter.anyFilterMatchingSubfilters(
                listOf(PHPickerFilter.imagesFilter, PHPickerFilter.videosFilter)
            )
            selectionLimit = 0
            selection = PHPickerConfigurationSelectionContinuousAndOrdered
            preselectedAssetIdentifiers = initial.toList()
            disabledCapabilities = PHPickerCapabilitiesSearch or
                    PHPickerCapabilitiesStagingArea or
                    PHPickerCapabilitiesSelectionActions
            edgesWithoutContentMargins = edgesWithoutBars(barsShown)
        }
    ).also { it.delegate = this }

    /** The albums and options bars, which cover most of the grid when the pane is small. */
    fun showBars(show: Boolean) {
        if (show == barsShown) return
        barsShown = show
        controller.updatePickerUsingConfiguration(
            PHPickerUpdateConfiguration().apply {
                selectionLimit = 0
                edgesWithoutContentMargins = edgesWithoutBars(show)
            }
        )
    }

    /** Unticks anything removed from the composer, or sent. */
    fun keepOnly(selected: Set<String>) {
        val stale = ticked - selected - loading
        if (stale.isEmpty()) return
        ticked = ticked - stale
        controller.deselectAssetsWithIdentifiers(stale.toList())
    }

    // Called on every tap with everything that's ticked, not just what changed
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        val results = didFinishPicking.filterIsInstance<PHPickerResult>()
        val now = results.mapNotNullTo(mutableSetOf()) { it.assetIdentifier }
        val before = ticked
        ticked = now

        (before - now).forEach {
            loading -= it
            onUnpicked(it)
        }
        results.forEach { result ->
            val id = result.assetIdentifier ?: return@forEach
            if (id !in before) load(result.itemProvider, id)
        }
    }

    private fun load(provider: NSItemProvider, id: String) {
        loading += id
        val type = if (provider.hasItemConformingToTypeIdentifier(UTTypeImage.identifier)) UTTypeImage else UTTypeMovie
        provider.loadFileRepresentationForContentType(type, openInPlace = false) { url, _, _ ->
            // The file is gone once this returns, so it has to be copied right here
            val copy = url?.let(::copyToTemp)
            dispatch_async(dispatch_get_main_queue()) {
                // Unticked while it was loading
                if (!loading.remove(id)) return@dispatch_async
                if (copy != null) {
                    onPicked(PlatformFile(copy), id)
                } else {
                    ticked = ticked - id
                    controller.deselectAssetsWithIdentifiers(listOf(id))
                }
            }
        }
    }
}

private fun edgesWithoutBars(barsShown: Boolean) =
    if (barsShown) NSDirectionalRectEdgeNone else NSDirectionalRectEdgeAll

@OptIn(ExperimentalForeignApi::class)
private fun copyToTemp(url: NSURL): NSURL? {
    val files = NSFileManager.defaultManager
    // Own folder each, since photos can share a name
    val folder = NSURL.fileURLWithPath(NSTemporaryDirectory() + NSUUID().UUIDString, isDirectory = true)
    val copy = folder.URLByAppendingPathComponent(url.lastPathComponent ?: "attachment") ?: return null
    val copied = files.createDirectoryAtURL(folder, withIntermediateDirectories = true, attributes = null, error = null) &&
            files.copyItemAtURL(url, toURL = copy, error = null)
    return copy.takeIf { copied }
}
