package com.example.a4_mahshid.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.a4_mahshid.models.Attractions


@Dao
interface AttractionDAO {

    @Query("SELECT * FROM attractions")
    suspend fun getAll(): List<Attractions>

    @Query("SELECT * FROM attractions WHERE category= :category")
    suspend fun getByCategory(category: String): List<Attractions>

    @Query("SELECT DISTINCT(category) FROM attractions")
    suspend fun getAllCategories(): List<String>

}