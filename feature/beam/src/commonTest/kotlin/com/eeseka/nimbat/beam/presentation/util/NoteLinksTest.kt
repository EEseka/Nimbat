package com.eeseka.nimbat.beam.presentation.util

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import com.eeseka.nimbat.beam.presentation.model.NoteLink
import kotlin.test.Test

class NoteLinksTest {

    @Test
    fun `a link on its own is found whole`() {
        assertThat(linksIn("https://kotlinconf.com/contest"))
            .containsExactly(NoteLink(start = 0, end = 30, url = "https://kotlinconf.com/contest"))
    }

    @Test
    fun `a link inside a sentence is found without the words around it`() {
        val text = "Please open my website: https://example.com/shop now"

        assertThat(linksIn(text)).containsExactly(NoteLink(start = 24, end = 48, url = "https://example.com/shop"))
    }

    @Test
    fun `punctuation ending the sentence is not part of the link`() {
        val text = "See (https://example.com/a), then http://example.org."

        assertThat(linksIn(text).map { text.substring(it.start, it.end) })
            .containsExactly("https://example.com/a", "http://example.org")
    }

    @Test
    fun `every link in a note is found`() {
        val text = "https://a.com and https://b.com"

        assertThat(linksIn(text).map { it.url }).containsExactly("https://a.com", "https://b.com")
    }

    @Test
    fun `a link starting with www opens over https`() {
        val text = "Tickets on www.kotlinconf.com"

        assertThat(linksIn(text)).containsExactly(NoteLink(start = 11, end = 29, url = "https://www.kotlinconf.com"))
    }

    @Test
    fun `text without a link has none`() {
        assertThat(linksIn("Dinner at 8? The usual place.")).isEmpty()
        assertThat(linksIn("It starts with https:// and nothing after")).isEmpty()
    }
}
