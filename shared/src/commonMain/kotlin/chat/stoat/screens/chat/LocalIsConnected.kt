package chat.stoat.screens.chat

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy

val LocalIsConnected = compositionLocalOf(structuralEqualityPolicy()) { false }
