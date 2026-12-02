package com.eeseka.nimbat.sound

/** The most bytes of a device's name a pairing message carries; a longer name is cut at a whole character. */
const val MAX_NAME_BYTES = 30

/** The highest pairing code: codes are 4 digits, 0000–9999. */
const val MAX_PAIRING_CODE = 9_999

private const val TYPE_JOIN: Byte = 1
private const val TYPE_WELCOME: Byte = 2
private const val TYPE_FULL: Byte = 3

/** Type, code (2 bytes) and nonce (2 bytes), at the front of every pairing message. */
private const val HEADER_BYTES = 5

/**
 * What two devices say to pair: the guest's [Join] gets [Welcome], or [Full] once the feature has its guests.
 * The guest's random [nonce] is echoed back so it takes only its own answer.
 */
sealed interface PairingMessage {
    val code: Int
    val nonce: Int

    data class Join(override val code: Int, override val nonce: Int, val name: String) : PairingMessage

    data class Welcome(
        override val code: Int,
        override val nonce: Int,
        val feature: Int,
        val name: String
    ) : PairingMessage

    data class Full(override val code: Int, override val nonce: Int) : PairingMessage
}

/** [newGuestName] is set only the first time the host lets that guest in. */
data class HostAnswer(val reply: PairingMessage, val newGuestName: String?)

/**
 * Answers joins with [code]: a repeated join (a missed welcome) is welcomed again, past [maxGuests] the rest hear
 * Full, and anything else gets no answer.
 */
class PairingHost(
    private val code: Int,
    private val feature: Int,
    private val name: String,
    private val maxGuests: Int
) {
    private val guestNonces = mutableSetOf<Int>()

    fun answer(message: PairingMessage): HostAnswer? {
        if (message !is PairingMessage.Join || message.code != code) return null
        val isKnown = message.nonce in guestNonces
        if (!isKnown && guestNonces.size >= maxGuests) {
            return HostAnswer(reply = PairingMessage.Full(code, message.nonce), newGuestName = null)
        }
        guestNonces += message.nonce
        return HostAnswer(
            reply = PairingMessage.Welcome(code, message.nonce, feature, name),
            newGuestName = message.name.takeIf { !isKnown }
        )
    }
}

/** Whether this is the host's answer to [join]: never a join (a guest hears its own) or another guest's answer. */
fun PairingMessage.isAnswerTo(join: PairingMessage.Join): Boolean =
    this !is PairingMessage.Join && code == join.code && nonce == join.nonce

/** The bytes [transmit] sends for this message. */
fun PairingMessage.toBytes(): ByteArray {
    require(code in 0..MAX_PAIRING_CODE) { "code must be 0–$MAX_PAIRING_CODE, was $code" }
    require(nonce in 0..0xFFFF) { "nonce must fit in 2 bytes, was $nonce" }
    return when (this) {
        is PairingMessage.Join -> header(TYPE_JOIN) + name.toNameBytes()
        is PairingMessage.Welcome -> {
            require(feature in 0..0xFF) { "feature must fit in 1 byte, was $feature" }
            header(TYPE_WELCOME) + feature.toByte() + name.toNameBytes()
        }
        is PairingMessage.Full -> header(TYPE_FULL)
    }
}

private fun PairingMessage.header(type: Byte): ByteArray =
    byteArrayOf(type, (code shr 8).toByte(), code.toByte(), (nonce shr 8).toByte(), nonce.toByte())

/** The pairing message in [bytes], or null when they aren't one (another kind of message, or cut short). */
fun pairingMessageOf(bytes: ByteArray): PairingMessage? {
    if (bytes.size < HEADER_BYTES) return null
    val code = bytes.unsignedPair(1)
    val nonce = bytes.unsignedPair(3)
    if (code > MAX_PAIRING_CODE) return null
    return when (bytes[0]) {
        TYPE_JOIN -> PairingMessage.Join(code, nonce, bytes.nameFrom(HEADER_BYTES) ?: return null)
        TYPE_WELCOME -> {
            if (bytes.size < HEADER_BYTES + 1) return null
            val feature = bytes[HEADER_BYTES].toInt() and 0xFF
            PairingMessage.Welcome(code, nonce, feature, bytes.nameFrom(HEADER_BYTES + 1) ?: return null)
        }
        TYPE_FULL -> if (bytes.size == HEADER_BYTES) PairingMessage.Full(code, nonce) else null
        else -> null
    }
}

private fun String.toNameBytes(): ByteArray = cutToBytes(MAX_NAME_BYTES).encodeToByteArray()

/** The longest start that fits [maxBytes] of UTF-8 without splitting a code point (a flag may lose a part). */
fun String.cutToBytes(maxBytes: Int): String {
    var end = 0
    var bytes = 0
    while (end < length) {
        val next = if (this[end].isHighSurrogate() && end + 1 < length) end + 2 else end + 1
        bytes += substring(end, next).encodeToByteArray().size
        if (bytes > maxBytes) break
        end = next
    }
    return substring(0, end)
}

private fun ByteArray.nameFrom(start: Int): String? =
    if (size - start > MAX_NAME_BYTES) null else copyOfRange(start, size).decodeToString()

private fun ByteArray.unsignedPair(at: Int): Int =
    ((this[at].toInt() and 0xFF) shl 8) or (this[at + 1].toInt() and 0xFF)
