package chat.stoat.composables.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSDate
import platform.Foundation.NSFileCreationDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSItemProvider
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.timeIntervalSinceNow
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
    DisposableEffect(picker) {
        onDispose { picker.close() }
    }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) { deleteOldCopies() }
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

    /** One pick being loaded, maybe from iCloud. Picking the same photo again makes a new one. */
    private class Load(val id: String) {
        var file: NSURL? = null
    }

    /** Ticked, but not handed to the host yet. In the order they were picked. */
    private val loads = mutableListOf<Load>()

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
        val stale = ticked - selected - loads.map { it.id }.toSet()
        if (stale.isEmpty()) return
        ticked = ticked - stale
        controller.deselectAssetsWithIdentifiers(stale.toList())
    }

    /**
     * Drops anything still loading. The draft belongs to whichever channel is open, so a slow
     * photo could otherwise end up in the next one.
     */
    fun close() {
        controller.delegate = null
        loads.forEach { it.file?.let(::deleteCopy) }
        loads.clear()
    }

    // Called on every tap with everything that's ticked, not just what changed
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        onTicked(
            didFinishPicking.filterIsInstance<PHPickerResult>().mapNotNull { result ->
                result.assetIdentifier?.let { it to result.itemProvider }
            }
        )
    }

    private fun onTicked(picks: List<Pair<String, NSItemProvider>>) {
        val before = ticked
        ticked = picks.mapTo(mutableSetOf()) { it.first }

        (before - ticked).forEach { id ->
            loads.firstOrNull { it.id == id }?.let {
                loads -= it
                it.file?.let(::deleteCopy)
            }
            onUnpicked(id)
        }
        picks.forEach { (id, provider) -> if (id !in before) load(provider, id) }
        handOver()
    }

    private fun load(provider: NSItemProvider, id: String) {
        val load = Load(id)
        loads += load
        val type = if (provider.hasItemConformingToTypeIdentifier(UTTypeImage.identifier)) UTTypeImage else UTTypeMovie
        provider.loadFileRepresentationForContentType(type, openInPlace = false) { url, _, _ ->
            // The file is gone once this returns, so it has to be copied right here
            val copy = url?.let(::copyToTemp)
            dispatch_async(dispatch_get_main_queue()) { onLoaded(load, copy) }
        }
    }

    private fun onLoaded(load: Load, copy: NSURL?) {
        // Unticked, or the pane closed, while it was loading
        if (load !in loads) {
            copy?.let(::deleteCopy)
            return
        }
        load.file = copy
        if (copy == null) {
            loads -= load
            ticked = ticked - load.id
            controller.deselectAssetsWithIdentifiers(listOf(load.id))
        }
        handOver()
    }

    /** Hands over what's loaded, holding back anything picked after one that's still loading. */
    private fun handOver() {
        while (true) {
            val load = loads.firstOrNull() ?: return
            val file = load.file ?: return
            loads -= load
            onPicked(PlatformFile(file), load.id)
        }
    }
}

private fun edgesWithoutBars(barsShown: Boolean) =
    if (barsShown) NSDirectionalRectEdgeNone else NSDirectionalRectEdgeAll

private val copiesFolder = NSURL.fileURLWithPath(NSTemporaryDirectory() + "picked-media", isDirectory = true)

@OptIn(ExperimentalForeignApi::class)
private fun copyToTemp(url: NSURL): NSURL? {
    val files = NSFileManager.defaultManager
    // Own folder each, since photos can share a name
    val folder = copiesFolder.URLByAppendingPathComponent(NSUUID().UUIDString) ?: return null
    val copy = folder.URLByAppendingPathComponent(url.lastPathComponent ?: "attachment") ?: return null
    val copied = files.createDirectoryAtURL(folder, withIntermediateDirectories = true, attributes = null, error = null) &&
            files.copyItemAtURL(url, toURL = copy, error = null)
    if (!copied) deleteCopy(copy)
    return copy.takeIf { copied }
}

@OptIn(ExperimentalForeignApi::class)
private fun deleteCopy(copy: NSURL) {
    copy.URLByDeletingLastPathComponent?.let { NSFileManager.defaultManager.removeItemAtURL(it, error = null) }
}

/**
 * The composer makes its own copy but doesn't say when it's done, so ours are cleared out the
 * next time the picker opens. Recent ones are left in case it's still copying.
 */
@OptIn(ExperimentalForeignApi::class)
private fun deleteOldCopies() {
    val files = NSFileManager.defaultManager
    val root = copiesFolder.path ?: return
    files.contentsOfDirectoryAtPath(root, error = null)?.forEach { name ->
        val folder = "$root/$name"
        val created = files.attributesOfItemAtPath(folder, error = null)?.get(NSFileCreationDate) as? NSDate
        if (created != null && created.timeIntervalSinceNow < -KEEP_COPIES_SECONDS) {
            files.removeItemAtPath(folder, error = null)
        }
    }
}

private const val KEEP_COPIES_SECONDS = 10 * 60.0
