package com.example.a4_mahshid.db
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.a4_mahshid.dao.AttractionDAO
import com.example.a4_mahshid.models.Attractions

@Database(entities = [Attractions::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun attractionDAO(): AttractionDAO
}