package chat.stoat.persistence

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import okio.Path.Companion.toPath

fun KVStorage(path: String): KVStorage =
    KVStorage(PreferenceDataStoreFactory.createWithPath { path.toPath() })

fun createDatabaseDriver(name: String): SqlDriver = NativeSqliteDriver(Database.Schema, name)
