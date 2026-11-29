package com.eeseka.nimbat.core.data.database.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    indices = [
        Index("measuredAtMillis")
    ]
)
data class BreatheMeasureEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val measuredAtMillis: Long,
    val durationMillis: Long,
    val breathsPerMinute: Int
)
