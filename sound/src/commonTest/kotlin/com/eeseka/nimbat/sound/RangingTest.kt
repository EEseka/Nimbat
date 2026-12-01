package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import kotlin.random.Random
import kotlin.test.Test

class RangingTest {
    private companion object {
        const val TRIP = 280 // ≈ 2 m

        /** Each device's own speaker to its own mic. */
        const val STARTER_SELF = 5
        const val REPLIER_SELF = 7

        /** On one shared timeline; each device starts listening at its own moment. */
        const val PING_PLAYS = 10_000
        const val REPLY_PLAYS = 40_000
    }

    private val pingNews = PingNews(meters = 1.23)
    private val replyNews = ReplyNews.ofGap(80_002.5)

    @Test
    fun `a pair is two chirps PAIR_SPACING apart`() {
        val samples = pairSamples(Role.Starter)
        val wave = UP_CHIRP.wave

        assertThat(samples.size).isEqualTo(PAIR_SPACING + wave.size)
        assertThat(samples[PAIR_SPACING + 1_200]).isEqualTo(wave[1_200])
    }

    @Test
    fun `the starter hears its own ping then the reply and its news`() {
        val heard = listenTo(exchange(startsAt = 0, isStarter = true), Random(1))

        assertThat(heard).isEqualTo(
            listOf(
                RangingSound.Ping(at = PING_PLAYS + STARTER_SELF + PAIR_SPACING / 2.0),
                RangingSound.Reply(at = REPLY_PLAYS + TRIP + PAIR_SPACING / 2.0, news = replyNews)
            )
        )
    }

    @Test
    fun `beepbeep gives the trip less each device's own speaker to mic path`() {
        val ownPaths = (STARTER_SELF + REPLIER_SELF) / 2.0

        assertThat(beepBeepMeters(gapHeardBy(isStarter = true), gapHeardBy(isStarter = false)))
            .isCloseTo(samplesToMeters(TRIP - ownPaths), 1e-9)
    }

    @Test
    fun `when each device started listening makes no difference`() {
        val early = gapHeardBy(isStarter = false, startsAt = 1_000)
        val late = gapHeardBy(isStarter = false, startsAt = 8_000)

        assertThat(early).isEqualTo(late)
    }

    @Test
    fun `a ping with news is heard once with its news`() {
        val recording = silence(0.2) + pingSamples(pingNews) + silence(1.0)

        assertThat(listenTo(recording, Random(9)))
            .isEqualTo(listOf(RangingSound.Ping(at = sampleCountFor(0.2) + NEWS_PAIR_SPACING / 2.0, news = pingNews)))
    }

    @Test
    fun `a replier takes a smeared ping as a ping and never as its own reply`() {
        val recording = silence(1.0).withPair(UP_CHIRP, at = 5_000).withPair(DOWN_CHIRP, at = 5_000, loudness = 1.1f)

        val heard = listenTo(recording, Random(11), Role.Replier)

        assertThat(heard.filterIsInstance<RangingSound.Ping>().size).isEqualTo(1)
        assertThat(heard.filterIsInstance<RangingSound.Reply>()).isEmpty()
    }

    @Test
    fun `a stuttering pair is not a ping`() {
        val recording = silence(1.0).withChirp(UP_CHIRP, at = 5_000).withChirp(UP_CHIRP, at = 5_000 + PAIR_SPACING + 50)

        assertThat(listenTo(recording, Random(2))).isEmpty()
    }

    @Test
    fun `a loud reply is never heard as a ping`() {
        val recording = silence(2.0).withPair(DOWN_CHIRP, at = 5_000, loudness = 10f)

        assertThat(listenTo(recording, Random(3)))
            .isEqualTo(listOf(RangingSound.Reply(5_000 + PAIR_SPACING / 2.0, news = null)))
    }

    @Test
    fun `a ping whose news is beyond repair is passed over`() {
        val random = Random(4)
        val ping = pingSamples(pingNews)
        for (i in NEWS_PAIR_SPACING + UP_CHIRP.wave.size until ping.size) ping[i] = random.nextFloat() * 2 - 1
        val recording = silence(0.2) + ping + silence(1.0)

        assertThat(listenTo(recording, random)).isEmpty()
    }

    @Test
    fun `a garbled reply tail still gives where the reply was heard`() {
        val random = Random(10)
        val reply = replySamples(replyNews)
        for (i in PAIR_SPACING + DOWN_CHIRP.wave.size until reply.size) reply[i] = random.nextFloat() * 2 - 1
        val recording = silence(0.2) + reply + silence(1.0)

        assertThat(listenTo(recording, random))
            .isEqualTo(listOf(RangingSound.Reply(at = sampleCountFor(0.2) + PAIR_SPACING / 2.0, news = null)))
    }

    @Test
    fun `a ping straight after a reply is heard`() {
        val recording = silence(0.2) + replySamples(replyNews) + pingSamples(null) + silence(1.0)
        val pingAt = sampleCountFor(0.2) + replySamples(replyNews).size + PAIR_SPACING / 2.0

        assertThat(listenTo(recording, Random(7)).filterIsInstance<RangingSound.Ping>())
            .isEqualTo(listOf(RangingSound.Ping(at = pingAt)))
    }

    @Test
    fun `a second round straight after the first is heard whole`() {
        // The replier needs at least 0.1 s to hear a ping before it answers
        val recording = silence(0.1) + pingSamples(null) + silence(0.1) + replySamples(ReplyNews(lastDigits = null)) +
            silence(0.2) + pingSamples(pingNews) + silence(0.1) + replySamples(replyNews) + silence(1.0)

        val news = listenTo(recording, Random(8)).map {
            when (it) {
                is RangingSound.Ping -> it.news
                is RangingSound.Reply -> it.news
            }
        }

        assertThat(news).isEqualTo(listOf(null, ReplyNews(lastDigits = null), pingNews, replyNews))
    }

    @Test
    fun `a modem message is not heard as an exchange`() {
        val recording = silence(0.3) + transmit("JOIN 4821 Emma's iPhone".encodeToByteArray()) + silence(1.0)

        assertThat(listenTo(recording, Random(6))).isEmpty()
    }

    @Test
    fun `an exchange is not heard as a modem message`() {
        val listener = MessageListener()

        assertThat(listener.hear(exchange(startsAt = 0, isStarter = true) + silence(2.0))).isEmpty()
    }

    @Test
    fun `news comes through a tail unchanged`() {
        val pings = listOf(PingNews(meters = -0.12), PingNews(meters = 3.47))
        val replies = listOf(ReplyNews.ofGap(23_456.5), ReplyNews(lastDigits = null))

        assertThat(pings.map { pingNewsOf(it.toBytes()) }).isEqualTo(pings)
        assertThat(replies.map { replyNewsOf(it.toBytes()) }).isEqualTo(replies)
    }

    @Test
    fun `the starter rebuilds the replier's gap from its last digits`() {
        val gap = 123_456.5
        val lastDigits = ReplyNews.ofGap(gap).lastDigits!!
        val twoTrips = listOf(-100.0, 0.0, 280.0, 5_600.0)

        val rebuilt = twoTrips.map { replierGap(starterGap = gap + it, lastDigits) }

        assertThat(rebuilt).isEqualTo(twoTrips.map { gap })
    }

    @Test
    fun `median takes the middle reading and ignores one wild ping`() {
        assertThat(median(listOf(2.01, 1.99, 9.5, 2.0, 2.02))).isEqualTo(2.01)
        assertThat(median(listOf(1.0, 3.0))).isEqualTo(2.0)
    }

    /** The gap one device hears from the starter's pair to the replier's. */
    private fun gapHeardBy(isStarter: Boolean, startsAt: Int = 0): Double {
        val role = if (isStarter) Role.Starter else Role.Replier
        val heard = listenTo(exchange(startsAt, isStarter), Random(startsAt), role)
        val ping = heard.filterIsInstance<RangingSound.Ping>().single()
        val reply = heard.filterIsInstance<RangingSound.Reply>().single()
        return reply.at - ping.at
    }

    /** What a device that started listening at [startsAt] records of a round, each sound arriving after its trip. */
    private fun exchange(startsAt: Int, isStarter: Boolean): FloatArray {
        fun arrives(playsAt: Int, isOwn: Boolean) = playsAt - startsAt + when {
            isOwn -> if (isStarter) STARTER_SELF else REPLIER_SELF
            else -> TRIP
        }
        return silence(3.0)
            .with(pingSamples(null), at = arrives(PING_PLAYS, isOwn = isStarter))
            .with(replySamples(replyNews), at = arrives(REPLY_PLAYS, isOwn = !isStarter))
    }

    private fun listenTo(recording: FloatArray, random: Random, role: Role = Role.Starter): List<RangingSound> {
        val listener = RangingListener(role)
        val heard = mutableListOf<RangingSound>()
        var at = 0
        while (at < recording.size) {
            val end = minOf(recording.size, at + random.nextInt(256, 8_192))
            heard += listener.hear(recording.copyOfRange(at, end))
            at = end
        }
        return heard
    }

    private fun silence(seconds: Double) = FloatArray(sampleCountFor(seconds))

    private fun FloatArray.with(sound: FloatArray, at: Int, loudness: Float = 1f): FloatArray {
        sound.forEachIndexed { j, value -> this[at + j] += value * loudness }
        return this
    }

    private fun FloatArray.withChirp(template: ChirpTemplate, at: Int, loudness: Float = 1f) =
        with(template.wave, at, loudness)

    private fun FloatArray.withPair(template: ChirpTemplate, at: Int, loudness: Float = 1f) =
        withChirp(template, at, loudness).withChirp(template, at + PAIR_SPACING, loudness)
}
