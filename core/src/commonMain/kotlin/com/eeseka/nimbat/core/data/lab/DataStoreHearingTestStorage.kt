package com.eeseka.nimbat.core.data.lab

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.eeseka.nimbat.core.domain.lab.HearingTestStorage
import com.eeseka.nimbat.core.domain.lab.model.HearingResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreHearingTestStorage(
    private val dataStore: DataStore<Preferences>
) : HearingTestStorage {

    private companion object {
        val TESTED_AT_KEY = longPreferencesKey("KEY_HEARING_TESTED_AT")
        val HIGHEST_HEARD_HZ_KEY = doublePreferencesKey("KEY_HEARING_HIGHEST_HEARD_HZ")
    }

    override val lastResult: Flow<HearingResult?> = dataStore.data.map { preferences ->
        preferences[TESTED_AT_KEY]?.let { testedAt ->
            HearingResult(highestHeardHz = preferences[HIGHEST_HEARD_HZ_KEY], testedAtMillis = testedAt)
        }
    }

    override suspend fun saveResult(result: HearingResult) {
        dataStore.edit { preferences ->
            preferences[TESTED_AT_KEY] = result.testedAtMillis
            val highest = result.highestHeardHz
            if (highest == null) preferences -= HIGHEST_HEARD_HZ_KEY else preferences[HIGHEST_HEARD_HZ_KEY] = highest
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences -= TESTED_AT_KEY
            preferences -= HIGHEST_HEARD_HZ_KEY
        }
    }
}
