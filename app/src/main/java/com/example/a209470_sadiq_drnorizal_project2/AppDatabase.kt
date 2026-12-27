package com.example.a209470_sadiq_drnorizal_project2

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// ROOM = local persistence. Data saved here stays on the phone after the app is closed.
//   Entity  = a table            (SolarProfile, Appliance in Models.kt)
//   DAO     = the functions that read/write the table (below)
//   Database = ties the entities and DAOs together (below)

@Dao
interface ApplianceDao {
    /** Flow: the list is re-emitted automatically whenever the table changes. */
    @Query("SELECT * FROM appliances ORDER BY id")
    fun observeAll(): Flow<List<Appliance>>

    @Insert
    suspend fun insert(appliance: Appliance)

    @Query("DELETE FROM appliances WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProfileDao {
    /** Emits null until the user has saved a profile once. */
    @Query("SELECT * FROM profile WHERE id = 1")
    fun observe(): Flow<SolarProfile?>

    /** REPLACE = insert the first time, overwrite after that. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: SolarProfile)
}

@Database(entities = [SolarProfile::class, Appliance::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun applianceDao(): ApplianceDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** One database object for the whole app (singleton). */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "solarcalc.db",
                ).build().also { instance = it }
            }
    }
}
