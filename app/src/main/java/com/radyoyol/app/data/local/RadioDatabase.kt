package com.radyoyol.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val stationId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recents")
data class RecentEntity(
    @PrimaryKey val stationId: String,
    val playedAt: Long = System.currentTimeMillis(),
)

@Dao
interface RadioDao {
    @Query("SELECT stationId FROM favorites ORDER BY addedAt DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT stationId FROM favorites ORDER BY addedAt DESC")
    suspend fun getFavoriteIds(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE stationId = :stationId)")
    suspend fun isFavorite(stationId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE stationId = :stationId")
    suspend fun deleteFavorite(stationId: String)

    @Query("SELECT stationId FROM recents ORDER BY playedAt DESC LIMIT 30")
    fun observeRecentIds(): Flow<List<String>>

    @Query("SELECT stationId FROM recents ORDER BY playedAt DESC LIMIT 30")
    suspend fun getRecentIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecent(entity: RecentEntity)
}

@Database(
    entities = [FavoriteEntity::class, RecentEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RadioDatabase : RoomDatabase() {
    abstract fun radioDao(): RadioDao

    companion object {
        @Volatile
        private var INSTANCE: RadioDatabase? = null

        fun getInstance(context: Context): RadioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RadioDatabase::class.java,
                    "radyoyol.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
