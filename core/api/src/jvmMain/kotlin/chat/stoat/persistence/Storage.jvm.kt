package chat.stoat.persistence

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import okio.Path.Companion.toOkioPath
import java.io.File

fun KVStorage(file: File): KVStorage =
    KVStorage(PreferenceDataStoreFactory.createWithPath { file.toOkioPath() })

fun createDatabaseDriver(file: File): SqlDriver =
    JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}", schema = Database.Schema)
