package com.eeseka.nimbat.beam.presentation.util

import com.eeseka.nimbat.beam.presentation.model.NoteLink
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private val LINK = Regex("""(?:https?://|www\.)[^\s<>"]+""", RegexOption.IGNORE_CASE)
private const val TRAILING = ".,!?;:'\")]}"

fun linksIn(text: String): ImmutableList<NoteLink> = LINK.findAll(text)
    .mapNotNull { match ->
        val link = match.value.trimEnd { it in TRAILING }
        if (link.endsWith("://") || link.equals("www.", ignoreCase = true)) return@mapNotNull null
        NoteLink(
            start = match.range.first,
            end = match.range.first + link.length,
            url = if (link.startsWith("www.", ignoreCase = true)) "https://$link" else link
        )
    }
    .toList()
    .toImmutableList()
