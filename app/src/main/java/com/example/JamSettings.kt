package com.example

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "jam_settings")
data class JamSettings(
    @PrimaryKey val id: Int = 1,
    val detectedKey: String,
    val selectedGenre: String
)
