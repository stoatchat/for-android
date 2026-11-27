package chat.stoat.api.routes.microservices.autumn

import chat.stoat.api.StoatHttp
import chat.stoat.core.model.data.STOAT_FILES
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray

class AttachmentTooLargeException(val limitBytes: Long) :
    Exception("Attachment exceeds $limitBytes bytes")

/**
 * Downloads an attachment and decodes it as UTF-8, replacing malformed sequences.
 * Reads at most [maxBytes] and throws [AttachmentTooLargeException] beyond that.
 */
@Suppress("ByteOrderMark")
suspend fun fetchAttachmentText(attachmentId: String, maxBytes: Long): String {
    return StoatHttp.prepareGet("$STOAT_FILES/attachments/$attachmentId").execute { response ->
        if (!response.status.isSuccess()) error("Failed to fetch attachment: ${response.status}")

        val declared = response.contentLength()
        if (declared != null && declared > maxBytes) throw AttachmentTooLargeException(maxBytes)

        val bytes = response.bodyAsChannel().readRemaining(maxBytes + 1).readByteArray()
        if (bytes.size > maxBytes) throw AttachmentTooLargeException(maxBytes)

        bytes.decodeToString()
            .removePrefix("﻿")
            .replace('\u0000', '�')
    }
}
