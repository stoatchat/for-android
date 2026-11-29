package chat.stoat.sheets

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import chat.stoat.api.StoatAPI
import chat.stoat.api.routes.user.fetchUserProfile
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.core.designsystem.components.rememberRemoteImageSampler
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.core.model.schemas.Profile
import chat.stoat.core.model.settings.Theme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.animateColorScheme
import com.materialkolor.ktx.themeColorOrNull
import com.materialkolor.rememberDynamicColorScheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Stable
internal class UserProfileState {
    var profile by mutableStateOf<Profile?>(null)
        internal set
    var loading by mutableStateOf(true)
        internal set
}

@Composable
internal fun rememberUserProfile(userId: String): UserProfileState {
    val state = remember(userId) { UserProfileState() }
    LaunchedEffect(userId) {
        try {
            state.profile = fetchUserProfile(userId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            error.printStackTrace()
        } finally {
            state.loading = false
        }
    }
    return state
}

internal fun bannerUrl(profile: Profile?): String? = profile?.background?.let {
    "$STOAT_FILES/backgrounds/${it.id}/${it.filename}"
}

/**
 * The colour a profile's own imagery suggests: the banner if there is one, else the avatar the
 * sheet shows. Null until the profile has loaded, and when neither image gives a usable colour.
 */
@Composable
internal fun rememberProfileSeed(userId: String, serverId: String?, profile: UserProfileState): Color? {
    val sampler = rememberRemoteImageSampler()
    val user = StoatAPI.userCache[userId]
    val member = serverId?.let { StoatAPI.members.getMember(it, userId) }

    val url = if (profile.loading) {
        null
    } else {
        bannerUrl(profile.profile)
            ?: member?.avatar?.let { "$STOAT_FILES/avatars/${it.id}" }
            ?: user?.avatar?.let { "$STOAT_FILES/avatars/${it.id}" }
    }

    var seed by remember(userId) { mutableStateOf<Color?>(null) }
    LaunchedEffect(url) {
        if (url == null) return@LaunchedEffect
        val bitmap = try {
            sampler(url)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        seed = bitmap?.let { withContext(Dispatchers.Default) { it.themeColorOrNull() } }
    }
    return seed
}

@Composable
internal fun ProfileColourTheme(seed: Color?, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val target = if (seed == null) {
        base
    } else {
        rememberDynamicColorScheme(
            seedColor = seed,
            isDark = LocalThemeIsDark.current,
            isAmoled = LoadedSettings.themeFor(isSystemInDarkTheme()) == Theme.Amoled,
            style = PaletteStyle.TonalSpot,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
    }

    MaterialTheme(
        colorScheme = animateColorScheme(target),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}
