package chat.stoat.settings.providers

import chat.stoat.api.StoatAPIHost

object AgeGateUnlockedStorageProvider {
    private val kv get() = StoatAPIHost.storage.kvStorage

    suspend fun setAgeGateUnlocked(unlocked: Boolean) {
        kv.set("ageGateUnlocked", unlocked)
    }

    suspend fun getAgeGateUnlocked(): Boolean {
        return kv.getBoolean("ageGateUnlocked") ?: false
    }
}
