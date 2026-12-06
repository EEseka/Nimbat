package com.eeseka.nimbat.sound

private const val BEEP_HZ = 1_320.0 // Small speakers can't play low notes; they and ears both do well here.

private const val TICK_SECONDS = 0.04
private const val NOTE_SECONDS = 0.08
private const val NOTE_GAP_SECONDS = 0.04

const val HEARING_BEEP_SECONDS = 0.6
const val HEARING_SLOT_COUNT = 3

/** A quick start or stop shakes a speaker into an audible tick, which would give away a tone too high to hear. */
private const val HEARING_FADE_SECONDS = 0.05

fun tickBeep(): FloatArray = tone(BEEP_HZ, TICK_SECONDS)

fun hearingBeep(frequencyHz: Double): FloatArray =
    tone(frequencyHz, HEARING_BEEP_SECONDS, fadeSeconds = HEARING_FADE_SECONDS)

fun spottedBeep(): FloatArray {
    val note = tone(BEEP_HZ, NOTE_SECONDS)
    val gap = FloatArray(sampleCountFor(NOTE_GAP_SECONDS))
    return note + gap + note + gap + note
}
