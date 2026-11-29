package chat.stoat.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import chat.stoat.composables.screens.splash.DisconnectedScreen
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.platform.rememberStatusBarResetter

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DefaultDestinationScreen(
    navigator: Navigator,
    nextDestination: Route? = null,
    isConnected: Boolean = false,
    onRetryConnection: () -> Unit = {}
) {
    val resetStatusBar = rememberStatusBarResetter()

    if (!isConnected) {
        DisconnectedScreen(
            onRetry = {
                onRetryConnection()
            }
        )
        return
    }

    LaunchedEffect(nextDestination) {
        nextDestination?.let {
            // The window can lose its transparent status bar before we leave this destination
            // See the other one in MainActivity.kt
            resetStatusBar()

            navigator.resetTo(it)
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (nextDestination == null) LoadingIndicator()
    }
}