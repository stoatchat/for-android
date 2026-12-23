package chat.stoat.composables.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import chat.stoat.core.designsystem.components.RemoteImage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.AVAudioSessionCategorySoloAmbient
import platform.AVFoundation.AVLayerVideoGravityResize
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerLayer
import platform.AVFoundation.AVPlayerLooper
import platform.AVFoundation.AVQueuePlayer
import platform.AVFoundation.muted
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.preventsDisplaySleepDuringVideoPlayback
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.QuartzCore.CATransaction
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIView

/** No playback on iOS yet: the duration stays unknown and play opens the file in the browser. */
@Composable
actual fun rememberAudioPlayback(url: String): AudioPlayback {
    val uriHandler = LocalUriHandler.current
    return remember(url, uriHandler) {
        object : AudioPlayback {
            override val currentTimeMillis = 0L
            override val durationMillis = -1L
            override val isPlaying = false
            override val isBuffering = false
            override fun seekTo(positionMillis: Long) = Unit
            override fun togglePlayback() = uriHandler.openUri(url)
        }
    }
}

@Composable
actual fun rememberAudioFileActions(
    url: String,
    filename: String,
    contentType: String,
): AudioFileActions {
    val uriHandler = LocalUriHandler.current
    return remember(url, uriHandler) {
        object : AudioFileActions {
            override fun save() = uriHandler.openUri(url)
            override fun shareUrl() = uriHandler.openUri(url)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun LoopingVideo(
    url: String,
    posterUrl: String?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
    val player = remember(url) { LoopingPlayer(url) }
    var ready by remember(url) { mutableStateOf(false) }

    DisposableEffect(player) {
        mixWithOtherAudio()
        player.queue.play()
        // iOS pauses video in the background and doesn't pick it back up on its own
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationDidBecomeActiveNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ -> player.queue.play() }
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(observer)
            player.release()
        }
    }
    LaunchedEffect(player) {
        while (!player.layer.readyForDisplay) delay(100)
        ready = true
    }

    val gravity = when (contentScale) {
        ContentScale.Fit, ContentScale.Inside -> AVLayerVideoGravityResizeAspect
        ContentScale.FillBounds -> AVLayerVideoGravityResize
        else -> AVLayerVideoGravityResizeAspectFill
    }

    Box(modifier.clipToBounds()) {
        UIKitView(
            factory = { PlayerLayerView(player.layer) },
            update = { it.playerLayer.videoGravity = gravity },
            modifier = Modifier.matchParentSize(),
            // Otherwise the video swallows taps meant for whatever it's inside
            properties = UIKitInteropProperties(
                isInteractive = false,
                isNativeAccessibilityEnabled = false,
            ),
        )
        if (!ready && posterUrl != null) {
            RemoteImage(
                url = posterUrl,
                description = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * GIFs are silent, so let them mix with other apps instead of pausing their music or videos.
 * Only the default mode is changed, so anything that has set up real audio keeps it.
 */
@OptIn(ExperimentalForeignApi::class)
private fun mixWithOtherAudio() {
    val session = AVAudioSession.sharedInstance()
    if (session.category == AVAudioSessionCategorySoloAmbient) {
        session.setCategory(AVAudioSessionCategoryAmbient, error = null)
    }
}

private class LoopingPlayer(url: String) {
    val queue = AVQueuePlayer()
    val layer = AVPlayerLayer.playerLayerWithPlayer(queue)
    private var looper: AVPlayerLooper? = null

    init {
        queue.muted = true
        queue.preventsDisplaySleepDuringVideoPlayback = false
        NSURL.URLWithString(url)?.let { nsUrl ->
            looper = AVPlayerLooper.playerLooperWithPlayer(queue, AVPlayerItem.playerItemWithURL(nsUrl))
        }
    }

    fun release() {
        queue.pause()
        looper?.disableLooping()
        looper = null
        queue.removeAllItems()
    }
}

/** Keeps the video layer sized to its view, since layers don't follow their view by themselves. */
@OptIn(ExperimentalForeignApi::class)
private class PlayerLayerView(val playerLayer: AVPlayerLayer) : UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)) {
    init {
        backgroundColor = UIColor.clearColor
        clipsToBounds = true
        layer.addSublayer(playerLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        playerLayer.frame = bounds
        CATransaction.commit()
    }
}
