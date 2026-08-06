package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.EcosStation
import com.example.data.model.FicheRevision
import com.example.data.model.QcmItem
import com.example.data.model.UserStats
import kotlinx.coroutines.flow.Flow

@Dao
interface MedDao {
    // QCMs
    @Query("SELECT * FROM qcm_items")
    fun getAllQcms(): Flow<List<QcmItem>>

    @Query("SELECT * FROM qcm_items WHERE specialty = :specialty")
    fun getQcmsBySpecialty(specialty: String): Flow<List<QcmItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQcms(qcms: List<QcmItem>)

    @Update
    suspend fun updateQcm(qcm: QcmItem)

    // ECOS
    @Query("SELECT * FROM ecos_stations")
    fun getAllEcos(): Flow<List<EcosStation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEcos(stations: List<EcosStation>)

    @Update
    suspend fun updateEcos(station: EcosStation)

    // Fiches
    @Query("SELECT * FROM fiche_items")
    fun getAllFiches(): Flow<List<FicheRevision>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiches(fiches: List<FicheRevision>)

    @Update
    suspend fun updateFiche(fiche: FicheRevision)

    // User Stats
    @Query("SELECT * FROM user_stats WHERE id = 1")
    fun getUserStats(): Flow<UserStats?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserStats(stats: UserStats)

    @Update
    suspend fun updateUserStats(stats: UserStats)
}
