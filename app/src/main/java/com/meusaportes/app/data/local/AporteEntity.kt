package com.meusaportes.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "aportes")
data class AporteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val valor: Double,
    val dataEpochDay: Long,
    val descricao: String = ""
) {
    val data: LocalDate
        get() = LocalDate.ofEpochDay(dataEpochDay)
}
