package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.powerlifter_companion.entities.Users
import kotlinx.coroutines.flow.Flow

@Dao
interface UsersDao {

    // Never use OnConflictStrategy.REPLACE here: replacing a user row deletes it
    // first, which would cascade-delete all of that user's data.
    @Insert
    suspend fun insertUser(user: Users)

    @Update
    suspend fun updateUser(users:Users)

    @Query("SELECT * FROM users WHERE user_id = :userId")
    suspend fun getUserById(userId: String): Users?

    @Query("SELECT * FROM users WHERE user_id = :userId")
    fun observeUser(userId: String): Flow<Users?>
}
