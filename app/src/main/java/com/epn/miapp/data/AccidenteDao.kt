package com.epn.miapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AccidenteDao {
    @Insert
    fun insert(accidente: Accidente): Long

    @Query("SELECT * FROM accidentes ORDER BY fechaRegistro DESC")
    fun getAll(): Flow<List<Accidente>>
}
