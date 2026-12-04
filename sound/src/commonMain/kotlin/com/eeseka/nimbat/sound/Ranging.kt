package com.eeseka.nimbat.sound

import kotlin.math.abs
import kotlin.math.roundToInt

const val RANGING_CHIRP_SECONDS = 0.05

const val PAIR_SPACING = 9_600 // 0.2 s

/** 0.25 s: the wider spacing tells the replier a tail follows. */
const val NEWS_PAIR_SPACING = 12_000

/** Recordings can skip or repeat samples, so a pair's spacing may stray this far. */
const val PAIR_TOLERANCE = 16

val UP_CHIRP = ChirpTemplate(NIMBAT_BAND_LOW_HZ, NIMBAT_BAND_HIGH_HZ, RANGING_CHIRP_SECONDS)
val DOWN_CHIRP = ChirpTemplate(NIMBAT_BAND_HIGH_HZ, NIMBAT_BAND_LOW_HZ, RANGING_CHIRP_SECONDS)

const val MIN_CHIRP_CLARITY_DB = 12.0

/** Lower, as the tail after a pair's second chirp raises the background. */
const val MIN_EXPECTED_CLARITY_DB = 6.0

/** Lets the chirp's echoes die down before the tail. */
private const val TAIL_GAP = SYMBOL_SIZE

enum class Role(internal val template: ChirpTemplate) {
    Starter(UP_CHIRP),
    Replier(DOWN_CHIRP),
}

fun pairSamples(role: Role): FloatArray = pair(role.template, PAIR_SPACING)

/** The starter's pair, or with [news] a wider pair and a tail carrying it. */
fun pingSamples(news: PingNews?): FloatArray {
    if (news == null) return pairSamples(Role.Starter)
    return pair(UP_CHIRP, NEWS_PAIR_SPACING) + FloatArray(TAIL_GAP) + tail(news.toBytes())
}

fun replySamples(news: ReplyNews): FloatArray = pairSamples(Role.Replier) + FloatArray(TAIL_GAP) + tail(news.toBytes())

private fun pair(template: ChirpTemplate, spacing: Int): FloatArray {
    val wave = template.wave
    val samples = FloatArray(spacing + wave.size)
    wave.copyInto(samples, destinationOffset = 0)
    wave.copyInto(samples, destinationOffset = spacing)
    return samples
}

data class PingNews(val meters: Double)

/** The replier's gap from the round before: this round's isn't known until its tail is already playing. */
data class ReplyNews(val lastDigits: Int?) {
    companion object {
        fun ofGap(gap: Double?): ReplyNews = ReplyNews(lastDigits = gap?.let { (it * 2).roundToInt().mod(GAP_WRAP) })
    }
}

// A tail's 16 bits: 2 for the kind of news (0 means a bad repair), 14 for the value
private const val VALUE_BITS = 14

const val GAP_WRAP = 1 shl VALUE_BITS

/** Devices touching read a little below zero, so two trips may dip this far before counting as a wrap. */
private const val LOWEST_TWO_TRIPS = 1_000

/** Rebuilds the replier's gap from its [lastDigits], for devices under 27 m apart. */
fun replierGap(starterGap: Double, lastDigits: Int): Double {
    val wrapped = ((starterGap * 2).roundToInt() - lastDigits).mod(GAP_WRAP)
    val twoTrips = if (wrapped > GAP_WRAP - LOWEST_TWO_TRIPS) wrapped - GAP_WRAP else wrapped
    return starterGap - twoTrips / 2.0
}

/** Half the difference of the two gaps is one trip, so neither device needs the other's clock. */
fun beepBeepMeters(
    starterGap: Double,
    replierGap: Double,
    temperatureC: Double = DEFAULT_TEMPERATURE_C,
): Double = samplesToMeters((starterGap - replierGap) / 2, temperatureC)

fun median(readings: List<Double>): Double {
    require(readings.isNotEmpty()) { "need at least one reading" }
    val sorted = readings.sorted()
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
}

/** Positions count samples since listening started; a pair's is its middle. */
sealed interface RangingSound {
    data class Ping(val at: Double, val news: PingNews? = null) : RangingSound

    /** [news] is null when the tail was beyond repair. */
    data class Reply(val at: Double, val news: ReplyNews?) : RangingSound
}

class RangingListener(role: Role) {
    private companion object {
        val CHIRP_SIZE = UP_CHIRP.wave.size
        const val WINDOW = 16_384

        /** The window less a chirp before and two after, so chirps cut off at its edges fall outside the step. */
        val STEP = WINDOW - 3 * CHIRP_SIZE

        val TAIL_OFFSET = CHIRP_SIZE + TAIL_GAP
        val UP_SPACINGS = listOf(PAIR_SPACING, NEWS_PAIR_SPACING)
        val DOWN_SPACINGS = listOf(PAIR_SPACING)

        /** 42 ms: speakers firing away from the listener can make a bounce louder than the direct sound. */
        const val EARLIEST_ARRIVAL = 2_000
        const val DIRECT_BAR = 0.25f
        const val OWN_EARLIEST_ARRIVAL = 1_200

        const val PEAK_WIDTH = 4

        /** A second chirp takes the same paths as its first. */
        const val SECOND_SHARE = 0.5f

        const val SKIP = 600 // A quarter chirp
        const val RECENT_CHIRPS = 4

        /** Below this, a spike is rounding in digital silence. */
        const val MIN_HEIGHT = 1e-4f

        /** A replier can hear the starter's chirps nearly as well under the down template, so it leans to pings. */
        const val PING_SHARE = 0.75f
        const val OWN_REPLY_SHARE = 1 / PING_SHARE
    }

    private val isReplier = role == Role.Replier
    private val upShare = if (isReplier) PING_SHARE else 1f
    private val downShare = if (isReplier) OWN_REPLY_SHARE else 1f

    /** A pair whose tail is still arriving. */
    private data class Waiting(val isPing: Boolean, val at: Double, val tailStart: Int)

    /** Where a chirp's [strongest] path arrived, and how far the direct sound [lead] it. */
    private data class Arrival(val strongest: Int, val lead: Int, val height: Float, val canStartPair: Boolean = true)

    private var samples = FloatArray(4 * SAMPLE_RATE)
    private var size = 0

    /** Samples dropped from the front of [samples] so far. */
    private var dropped = 0
    private var searchFrom = 0
    private val ups = ArrayDeque<Arrival>()
    private val downs = ArrayDeque<Arrival>()
    private val waiting = mutableListOf<Waiting>()

    /** Nothing else plays during a tail, so a chirp found inside one is a tone. */
    private val tails = ArrayDeque<IntRange>()

    fun hear(block: FloatArray): List<RangingSound> {
        append(block)
        val heard = mutableListOf<RangingSound>()
        while (searchFrom - dropped + STEP + 2 * CHIRP_SIZE <= size) {
            heard += searchStep(searchFrom)
            searchFrom += STEP
        }
        heard += readTails()
        dropBefore(minOf(searchFrom - CHIRP_SIZE, waiting.minOfOrNull { it.tailStart } ?: searchFrom))
        return heard
    }

    private fun searchStep(stepStart: Int): List<RangingSound> {
        val windowStart = stepStart - CHIRP_SIZE
        val window = Spectrum(FloatArray(WINDOW) { samples.getOrElse(windowStart - dropped + it) { 0f } })
        val upFinder = Finder(window, UP_CHIRP)
        val downFinder = Finder(window, DOWN_CHIRP)
        val upRival = Rival(downFinder, upShare, isOtherDevice = isReplier)
        val downRival = Rival(upFinder, downShare, isOtherDevice = !isReplier)
        val pings = secondsDue(upFinder, upRival, ups, UP_SPACINGS, windowStart).mapNotNull { onUp(it) }
        secondsDue(downFinder, downRival, downs, DOWN_SPACINGS, windowStart).forEach { onDown(it) }
        val laterPings = generateSequence {
            chirpIn(upFinder, upRival, after = ups.lastOrNull(), windowStart) { ups.completesPair(it, UP_SPACINGS) }
        }.mapNotNull { onUp(it) }.toList()
        generateSequence {
            chirpIn(downFinder, downRival, after = downs.lastOrNull(), windowStart) {
                downs.completesPair(it, DOWN_SPACINGS)
            }
        }.forEach { onDown(it) }
        return pings + laterPings
    }

    /** The other kind's template, and the [share] of its score a chirp must beat. */
    private class Rival(private val finder: Finder, private val share: Float, val isOtherDevice: Boolean) {
        fun isBeatenBy(score: Float, from: Int, until: Int): Boolean = score > share * finder.heightBetween(from, until)
    }

    /** Looked for right where due: a different path can win each chirp, but the paths stay put between the two. */
    private fun secondsDue(
        finder: Finder,
        rival: Rival,
        chirps: ArrayDeque<Arrival>,
        spacings: List<Int>,
        windowStart: Int
    ): List<Arrival> =
        chirps.filter { first ->
            first.canStartPair && chirps.none { second -> spacings.any { first.isPartnerOf(second.strongest, it) } }
        }.flatMap { first -> spacings.mapNotNull { spacing -> secondDue(finder, rival, first, spacing, windowStart) } }

    private fun secondDue(finder: Finder, rival: Rival, first: Arrival, spacing: Int, windowStart: Int): Arrival? {
        val due = first.strongest + spacing - windowStart
        if (due !in CHIRP_SIZE until CHIRP_SIZE + STEP) return null
        val peak = finder.peakBetween(due - PAIR_TOLERANCE, due + PAIR_TOLERANCE + 1) ?: return null
        if (abs(peak - due) == PAIR_TOLERANCE || isInTail(windowStart + peak)) return null
        val height = finder.heightBetween(peak, peak + 1)
        val isOwnKind = rival.isBeatenBy(
            finder.heightBetween(peak - CHIRP_SIZE, peak + CHIRP_SIZE),
            peak - CHIRP_SIZE,
            peak + CHIRP_SIZE
        )
        return Arrival(strongest = windowStart + peak, lead = first.lead, height = height)
            .takeIf { isOwnKind && height >= SECOND_SHARE * first.height }
    }

    private fun ArrayDeque<Arrival>.completesPair(at: Int, spacings: List<Int>): Boolean =
        spacings.any { partnerOf(at, it) != null }

    /** A clear chirp whose strongest path arrives in this step, past the echoes of the one found [after]. */
    private fun chirpIn(
        finder: Finder,
        rival: Rival,
        after: Arrival?,
        windowStart: Int,
        isExpectedAt: (Int) -> Boolean
    ): Arrival? {
        val stepEnd = CHIRP_SIZE + STEP
        val floor = maxOf(CHIRP_SIZE, (after?.strongest ?: (Int.MIN_VALUE / 2)) + CHIRP_SIZE - windowStart)
        var from = floor
        while (from < stepEnd) {
            val strongest = finder.find(from = from, bar = 1f, until = stepEnd) ?: return null
            val isExpected = isExpectedAt(windowStart + strongest.sample)
            if (strongest.clarityDb < if (isExpected) MIN_EXPECTED_CLARITY_DB else MIN_CHIRP_CLARITY_DB) return null
            val nearFrom = strongest.sample - CHIRP_SIZE
            val nearUntil = strongest.sample + CHIRP_SIZE
            val top = finder.heightBetween(strongest.sample - PEAK_WIDTH, strongest.sample + PEAK_WIDTH)
            if (top < MIN_HEIGHT) return null
            // Not the flank of a chirp peaking in another step, a tail's tone or the other kind
            val isChirp = finder.heightBetween(nearFrom, nearUntil) <= top &&
                rival.isBeatenBy(top, nearFrom, nearUntil) && !isInTail(windowStart + strongest.sample)
            if (isChirp) {
                val lookBack = if (rival.isOtherDevice) EARLIEST_ARRIVAL else OWN_EARLIEST_ARRIVAL
                val bar = if (rival.isOtherDevice) DIRECT_BAR else ARRIVAL_BAR
                val first = finder.find(from = maxOf(floor, strongest.sample - lookBack), bar = bar) ?: strongest
                val lead = strongest.sample - first.sample
                return Arrival(strongest = windowStart + strongest.sample, lead = lead, height = top)
            }
            from = strongest.sample + SKIP
        }
        return null
    }

    /** A ping without news is reported at once; one with news once its tail arrives. */
    private fun onUp(arrival: Arrival): RangingSound? {
        val first = ups.partnerOf(arrival.strongest, PAIR_SPACING)
        val newsFirst = ups.partnerOf(arrival.strongest, NEWS_PAIR_SPACING)
        ups.remember(arrival.copy(canStartPair = first == null && newsFirst == null))
        if (newsFirst != null) waitForTail(isPing = true, at = middleOf(newsFirst, arrival), arrival)
        return first?.let { RangingSound.Ping(at = middleOf(it, arrival)) }
    }

    private fun onDown(arrival: Arrival) {
        val first = downs.partnerOf(arrival.strongest, PAIR_SPACING)
        downs.remember(arrival.copy(canStartPair = first == null))
        if (first != null) waitForTail(isPing = false, at = middleOf(first, arrival), arrival)
    }

    private fun waitForTail(isPing: Boolean, at: Double, second: Arrival) {
        val tailStart = second.strongest + TAIL_OFFSET
        waiting += Waiting(isPing, at, tailStart)
        tails.addLast(tailStart until tailStart + TAIL_SIZE)
        if (tails.size > RECENT_CHIRPS) tails.removeFirst()
    }

    /** A pair's second chirp can't start a pair, or a tail's tone could finish one. */
    private fun ArrayDeque<Arrival>.partnerOf(at: Int, spacing: Int): Arrival? =
        lastOrNull { it.canStartPair && it.isPartnerOf(at, spacing) }

    private fun isInTail(at: Int): Boolean = tails.any { at in it }

    private fun Arrival.isPartnerOf(at: Int, spacing: Int): Boolean = abs(at - strongest - spacing) <= PAIR_TOLERANCE

    /** Both chirps took the same paths, so the longer lead counts for both. */
    private fun middleOf(first: Arrival, second: Arrival): Double =
        (first.strongest + second.strongest) / 2.0 - maxOf(first.lead, second.lead)

    /** A ping whose news doesn't read is dropped: a modem message's tones can pass for a wide pair. */
    private fun readTails(): List<RangingSound> {
        val ready = waiting.filter { it.tailStart + TAIL_SIZE <= dropped + size }.sortedBy { it.tailStart }
        waiting -= ready.toSet()
        return ready.mapNotNull { tail ->
            val bytes = readTail(samples, tail.tailStart - dropped)
            if (tail.isPing) {
                bytes?.let(::pingNewsOf)?.let { RangingSound.Ping(at = tail.at, news = it) }
            } else {
                RangingSound.Reply(at = tail.at, news = bytes?.let(::replyNewsOf))
            }
        }
    }

    private fun ArrayDeque<Arrival>.remember(arrival: Arrival) {
        addLast(arrival)
        if (size > RECENT_CHIRPS) removeFirst()
    }

    private fun append(block: FloatArray) {
        if (size + block.size > samples.size) samples = samples.copyOf(maxOf(samples.size * 2, size + block.size))
        block.copyInto(samples, destinationOffset = size)
        size += block.size
    }

    private fun dropBefore(position: Int) {
        val count = (position - dropped).coerceIn(0, size)
        if (count < SAMPLE_RATE) return
        samples.copyInto(samples, destinationOffset = 0, startIndex = count, endIndex = size)
        size -= count
        dropped += count
    }
}

private const val NEWS_DISTANCE = 1
private const val NEWS_GAP = 2
private const val NEWS_NO_GAP = 3
private const val MAX_VALUE = GAP_WRAP - 1

/** Centimetres from −1 m. */
private const val CENTIMETERS_BELOW_ZERO = 100

internal fun PingNews.toBytes(): ByteArray {
    val value = ((meters * 100).roundToInt() + CENTIMETERS_BELOW_ZERO).coerceIn(0, MAX_VALUE)
    return newsBytes(NEWS_DISTANCE, value)
}

internal fun pingNewsOf(bytes: ByteArray): PingNews? {
    val (kind, value) = kindAndValueOf(bytes)
    if (kind != NEWS_DISTANCE) return null
    return PingNews(meters = (value - CENTIMETERS_BELOW_ZERO) / 100.0)
}

internal fun ReplyNews.toBytes(): ByteArray =
    if (lastDigits == null) newsBytes(NEWS_NO_GAP, 0) else newsBytes(NEWS_GAP, lastDigits)

internal fun replyNewsOf(bytes: ByteArray): ReplyNews? {
    val (kind, value) = kindAndValueOf(bytes)
    return when (kind) {
        NEWS_GAP -> ReplyNews(lastDigits = value)
        NEWS_NO_GAP if value == 0 -> ReplyNews(lastDigits = null)
        else -> null
    }
}

private fun newsBytes(kind: Int, value: Int): ByteArray {
    val bits = (kind shl VALUE_BITS) or value
    return byteArrayOf((bits shr 8).toByte(), bits.toByte())
}

private fun kindAndValueOf(bytes: ByteArray): Pair<Int, Int> {
    val bits = ((bytes[0].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
    return (bits shr VALUE_BITS) to (bits and MAX_VALUE)
}
