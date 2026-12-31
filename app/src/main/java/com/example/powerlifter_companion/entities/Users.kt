package com.example.powerlifter_companion.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users",
)
data class Users(

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "user_id")
    val userId: Long = 0,
    val name: String,
    val email: String?,

    // Null until onboarding asks for it. Selects the DOTS coefficients.
    val sex: Sex? = null,

    // Birth year rather than age, so it never goes stale.
    @ColumnInfo(name = "birth_year")
    val birthYear: Int? = null,

    // Null means onboarding still has to run.
    @ColumnInfo(name = "onboarding_completed_at")
    val onboardingCompletedAt: Long? = null
)
