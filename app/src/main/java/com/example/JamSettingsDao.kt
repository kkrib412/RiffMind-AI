package com.example

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JamSettingsDao {
    @Query("SELECT * FROM jam_settings WHERE id = 1")
    fun getSettingsFlow(): Flow<JamSettings?>

    @Query("SELECT * FROM jam_settings WHERE id = 1")
    suspend fun getSettings(): JamSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: JamSettings)
}
