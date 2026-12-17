package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Stores debug-only notification filtering decisions WITHOUT storing any raw mail text.
 */
@Entity(tableName = "uni_mail_debug_logs")
data class UniMailDebugLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val timestamp: Long = System.currentTimeMillis(),
  val sourceApp: String, // e.g., "Gmail", "Outlook", "Other App"
  val matchedField: String, // e.g., "EXTRA_SUB_TEXT", "EXTRA_TITLE", "Package Filter"
  val decision: String, // "Accepted" or "Skipped"
  val reason: String, // Decision explanation with no mail body text
)

@Dao
interface UniMailDebugLogDao {
  @Query("SELECT * FROM uni_mail_debug_logs ORDER BY timestamp DESC LIMIT 100")
  fun observeLogs(): Flow<List<UniMailDebugLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: UniMailDebugLogEntity)

  @Query("DELETE FROM uni_mail_debug_logs")
  suspend fun clearLogs()
}
