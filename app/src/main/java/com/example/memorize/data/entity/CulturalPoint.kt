package com.example.memorize.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade que representa um ponto de interesse cultural (Obra, Fotografia ou Sala de Museu)
 * associado a um emissor BLE (Beacon).
 */
@Entity(tableName = "cultural_points")
data class CulturalPoint(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val beaconUuid: String,
    val major: Int = 0,
    val minor: Int = 0,
    val title: String,
    val roomName: String,
    val audioDescription: String,
    val reminiscenceQuestion: String,
    val imageResName: String? = null,
    val targetMode: String = "ALL" // "ALL", "BLIND", "ALZHEIMER"
)
