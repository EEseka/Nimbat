package com.eeseka.nimbat.core.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.eeseka.nimbat.core.data.database.entities.BreatheMeasureEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BreatheDao {

    @Insert
    suspend fun insertMeasure(measure: BreatheMeasureEntity)

    @Query("SELECT * FROM breathemeasureentity ORDER BY measuredAtMillis DESC")
    fun getMeasures(): Flow<List<BreatheMeasureEntity>>

    @Query(
        """
        DELETE FROM breathemeasureentity
        WHERE id NOT IN (
            SELECT id FROM breathemeasureentity ORDER BY measuredAtMillis DESC LIMIT :keep
        )
    """
    )
    suspend fun deleteOldMeasures(keep: Int)

    @Query("DELETE FROM breathemeasureentity")
    suspend fun deleteAllMeasures()
}
