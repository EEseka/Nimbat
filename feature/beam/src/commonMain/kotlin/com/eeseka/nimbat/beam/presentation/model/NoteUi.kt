package com.eeseka.nimbat.beam.presentation.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class NoteUi(
    val id: Long,
    val text: String,
    val status: NoteStatus,
    val links: ImmutableList<NoteLink> = persistentListOf()
)
