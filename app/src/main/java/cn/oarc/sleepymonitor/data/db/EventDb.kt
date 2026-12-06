package cn.oarc.sleepymonitor.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trigger_events")
data class TriggerEventRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val label: String,
    val timestamp: Long,
    val durMs: Long,
    val sessionId: String?,
    val extras: String?,
)

@Dao
interface TriggerEventDao {

    @Insert
    suspend fun insert(row: TriggerEventRow): Long

    @Query("SELECT * FROM trigger_events ORDER BY timestamp DESC")
    fun allDesc(): Flow<List<TriggerEventRow>>

    @Query("SELECT * FROM trigger_events WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp ASC")
    suspend fun between(start: Long, end: Long): List<TriggerEventRow>

    @Query("DELETE FROM trigger_events")
    suspend fun clear()
}

@Database(entities = [TriggerEventRow::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun triggerEventDao(): TriggerEventDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sleepymonitor.db",
                ).build().also { instance = it }
            }
    }
}
