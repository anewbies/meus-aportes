package com.meusaportes.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AporteDao {

    @Query("SELECT * FROM aportes ORDER BY dataEpochDay DESC, id DESC")
    fun observarTodos(): Flow<List<AporteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(aporte: AporteEntity): Long

    @Update
    suspend fun atualizar(aporte: AporteEntity)

    @Delete
    suspend fun excluir(aporte: AporteEntity)

    @Query("DELETE FROM aportes WHERE id = :id")
    suspend fun excluirPorId(id: Long)
}
