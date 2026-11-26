package com.example.memorize.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade que guarda os registos de visita ("Caderno de Recordações")
 * para rever mais tarde em família ou com cuidadores.
 */
@Entity(tableName = "visit_records")
data class VisitRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val culturalPointId: Long,
    val pointTitle: String,
    val roomName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String? = null
)
