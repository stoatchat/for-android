package chat.stoat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chat.stoat.api.HitRateLimitException
import chat.stoat.api.StoatAPI
import chat.stoat.api.StoatHttp
import chat.stoat.api.api
import chat.stoat.api.routes.microservices.geo.queryGeo
import chat.stoat.api.routes.microservices.health.healthCheck
import chat.stoat.api.routes.onboard.needsOnboarding
import chat.stoat.api.settings.Experiments
import chat.stoat.api.settings.GeoStateProvider
import chat.stoat.core.model.schemas.HealthNotice
import chat.stoat.navigation.Route
import chat.stoat.persistence.KVStorage
import chat.stoat.platform.NetworkStatus
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.rate_limit_toast
import co.touchlab.kermit.Logger
import io.ktor.client.request.get
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class AppEntrypointViewModel(
    private val kvStorage: KVStorage,
    private val networkStatus: NetworkStatus,
) : ViewModel() {
    val nextDestination = MutableStateFlow<Route?>(null)
    var isConnected = MutableStateFlow(false)
    val isReady = MutableStateFlow(false)
    val couldNotLogIn = MutableStateFlow(false)

    /** One-off messages for the UI to show as toasts. */
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 1)

    private suspend fun canReachStoat(): Boolean {
        try {
            val res = StoatHttp.get("/".api())
            return res.status.value == 200
        } catch (e: Exception) {
            return false
        }
    }

    private suspend fun startWithDestination(destination: Route) {
        nextDestination.emit(destination)
        isReady.emit(true)
    }

    private suspend fun startWithoutDestination() {
        isReady.emit(true)
    }

    private fun doPreStartupTasks() {
        Logger.withTag("AppEntrypoint").d("Performing pre-startup tasks")
        viewModelScope.launch {
            Logger.withTag("AppEntrypoint").d("Hydrating Experiments from KV")
            Experiments.hydrateWithKv()
            Logger.withTag("AppEntrypoint").d("Performing health check")
            doHealthCheck()
            Logger.withTag("AppEntrypoint").d("Performing update geo state")
            updateGeoState()
        }
    }

    private suspend fun updateGeoState() {
        try {
            Logger.withTag("AppEntrypoint").d("Querying geo state")
            GeoStateProvider.updateGeoState(queryGeo())
        } catch (e: Exception) {
            Logger.withTag("AppEntrypoint").e("Failed to query geo state", e)
        }
    }

    fun checkLoggedInState() {
        viewModelScope.launch {
            Logger.withTag("AppEntrypoint").d("Checking logged in state")

            isConnected.emit(networkStatus.isOnline())

            Logger.withTag("AppEntrypoint").d("Checking if we can reach Stoat")

            if (!isConnected.value) return@launch startWithoutDestination()

            Logger.withTag("AppEntrypoint").d("We can reach Stoat, checking if we're logged in")

            val token = kvStorage.get("sessionToken")
                ?: return@launch startWithDestination(Route.Login.Greeting)
            val id = kvStorage.get("sessionId") ?: ""

            Logger.withTag("AppEntrypoint").d("We have a session token, checking if it's valid and if we can still reach Stoat")

            val canReachStoat = canReachStoat()
            val valid = try {
                StoatAPI.checkSessionToken(token)
            } catch (e: Throwable) {
                false
            }

            if (canReachStoat && !valid) {
                Logger.withTag("AppEntrypoint").d("Session token is invalid, could not log in")
                couldNotLogIn.emit(true)
            } else {
                try {
                    Logger.withTag("AppEntrypoint").d("Session token is valid, checking onboarding state")
                    val onboard = needsOnboarding(token)
                    if (onboard) {
                        Logger.withTag("AppEntrypoint").d("Onboarding state is incomplete, starting onboarding")
                        startWithDestination(Route.Register.Onboarding)
                        return@launch
                    }
                } catch (e: HitRateLimitException) {
                    Logger.withTag("AppEntrypoint").e("Rate limited while checking onboarding state", e)
                    toasts.tryEmit(getString(Res.string.rate_limit_toast))
                    return@launch startWithoutDestination()
                } catch (e: Exception) {
                    Logger.withTag("AppEntrypoint").e("Failed to check onboarding state, could not log in", e)
                    couldNotLogIn.emit(true)
                }

                try {
                    Logger.withTag("AppEntrypoint").d("Onboarding state is complete, logging in")
                    StoatAPI.loginAs(token)
                    StoatAPI.setSessionId(id)
                    if (Experiments.usePolar.isEnabled) {
                        startWithDestination(Route.Main.Home)
                    } else {
                        startWithDestination(Route.Chat)
                    }
                } catch (e: Exception) {
                    Logger.withTag("AppEntrypoint").e("Failed to login, could not log in", e)
                    couldNotLogIn.emit(true)
                }
            }
        }
    }

    fun logOut() {
        viewModelScope.launch {
            kvStorage.remove("sessionToken")
            kvStorage.remove("sessionId")
            kvStorage.remove("selfId")
            kvStorage.remove("selfName")
            kvStorage.remove("selfAvatarUrl")
            startWithDestination(Route.Login.Greeting)
        }
    }

    fun finishOnboarding() {
        nextDestination.value = null
        checkLoggedInState()
    }

    val activeAlert = MutableStateFlow<HealthNotice?>(null)
    val isAlertActive = MutableStateFlow(false)

    private fun doHealthCheck() {
        viewModelScope.launch {
            try {
                val health = healthCheck()
                if (health.alert != null) {
                    activeAlert.emit(health)
                    isAlertActive.emit(true)
                }
            } catch (e: Exception) {
                Logger.withTag("AppEntrypoint").e("Failed to perform health check", e)
            }
        }
    }

    fun onDismissHealthAlert() {
        viewModelScope.launch {
            activeAlert.emit(null)
            isAlertActive.emit(false)
        }
    }

    fun onDismissLoginError() {
        viewModelScope.launch {
            couldNotLogIn.emit(false)
        }
    }

    init {
        Logger.withTag("AppEntrypoint").d("Starting up")
        doPreStartupTasks()
        checkLoggedInState()
    }
}
