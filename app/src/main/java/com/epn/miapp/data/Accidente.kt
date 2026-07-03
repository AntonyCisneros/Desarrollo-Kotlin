package com.epn.miapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accidentes")
data class Accidente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipoAccidente: String,
    val fecha: String,
    val matricula: String,
    val nombreConductor: String,
    val cedulaConductor: String,
    val observaciones: String,
    val fotoUri: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val fechaRegistro: Long = System.currentTimeMillis()
)
