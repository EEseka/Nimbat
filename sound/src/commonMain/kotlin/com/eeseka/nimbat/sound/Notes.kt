package com.eeseka.nimbat.sound

private const val TYPE_NOTE: Byte = 4
private const val TYPE_GOT_IT: Byte = 5

private const val NOTE_HEADER_BYTES = 3

const val MAX_NOTE_BYTES = MAX_MESSAGE_BYTES - NOTE_HEADER_BYTES

/**
 * What two paired devices say to pass a note: a [Note] is answered with [GotIt] carrying its [id], so the sender
 * knows it landed and the receiver can tell a resent note from a new one.
 */
sealed interface NoteMessage {
    val id: Int

    data class Note(override val id: Int, val text: String) : NoteMessage

    data class GotIt(override val id: Int) : NoteMessage
}

fun NoteMessage.toBytes(): ByteArray {
    require(id in 0..0xFFFF) { "id must fit in 2 bytes, was $id" }
    return when (this) {
        is NoteMessage.Note -> {
            val text = text.encodeToByteArray()
            require(text.size <= MAX_NOTE_BYTES) { "at most $MAX_NOTE_BYTES bytes of text, was ${text.size}" }
            header(TYPE_NOTE) + text
        }
        is NoteMessage.GotIt -> header(TYPE_GOT_IT)
    }
}

fun noteSamples(text: String): Int = messageSamples(NOTE_HEADER_BYTES + text.encodeToByteArray().size)

fun noteMessageOf(bytes: ByteArray): NoteMessage? {
    if (bytes.size < NOTE_HEADER_BYTES) return null
    val id = ((bytes[1].toInt() and 0xFF) shl 8) or (bytes[2].toInt() and 0xFF)
    return when (bytes[0]) {
        TYPE_NOTE -> NoteMessage.Note(id, bytes.copyOfRange(NOTE_HEADER_BYTES, bytes.size).decodeToString())
        TYPE_GOT_IT -> if (bytes.size == NOTE_HEADER_BYTES) NoteMessage.GotIt(id) else null
        else -> null
    }
}

private fun NoteMessage.header(type: Byte): ByteArray = byteArrayOf(type, (id shr 8).toByte(), id.toByte())
