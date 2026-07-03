package com.epn.miapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Accidente::class], version = 1, exportSchema = false)
abstract class AccidenteDatabase : RoomDatabase() {
    abstract fun accidenteDao(): AccidenteDao

    companion object {
        @Volatile
        private var INSTANCE: AccidenteDatabase? = null

        fun getInstance(context: Context): AccidenteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AccidenteDatabase::class.java,
                    "accidentes_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
