package com.example.a4_mahshid.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attractions")
data class Attractions(
    @PrimaryKey val id: Int,
    val name :String,
    val category:String,
    val desc:String,
    val lat: Double,
    val lng:Double
)