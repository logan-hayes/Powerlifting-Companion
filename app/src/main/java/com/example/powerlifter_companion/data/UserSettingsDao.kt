package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.powerlifter_companion.entities.UserSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface UserSettingsDao {

    @Insert
    suspend fun insertUserSettings(userSettings: UserSettings)

    @Update
    suspend fun updateUserSettings(userSettings: UserSettings)

    @Query("SELECT * FROM user_settings WHERE user_id = :userId")
    fun getUserSettings(userId: String): Flow<UserSettings?>

    // One-time read for use inside a transaction.
    @Query("SELECT * FROM user_settings WHERE user_id = :userId")
    suspend fun getUserSettingsOnce(userId: String): UserSettings?
}
