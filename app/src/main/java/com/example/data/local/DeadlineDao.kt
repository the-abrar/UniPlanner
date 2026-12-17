package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeadlineDao {
  @Transaction
  @Query("SELECT * FROM deadlines ORDER BY dueDateEpochMillis ASC")
  fun observeDeadlinesWithSubject(): Flow<List<DeadlineWithSubject>>

  @Transaction
  @Query("SELECT * FROM deadlines WHERE id = :deadlineId")
  suspend fun getDeadlineWithSubjectOnce(deadlineId: Long): DeadlineWithSubject?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDeadline(deadline: DeadlineEntity): Long

  @Update
  suspend fun updateDeadline(deadline: DeadlineEntity)

  @Query("UPDATE deadlines SET isCompleted = :completed WHERE id = :deadlineId")
  suspend fun setDeadlineCompleted(deadlineId: Long, completed: Boolean)

  @Query("DELETE FROM deadlines WHERE id = :deadlineId")
  suspend fun deleteDeadlineById(deadlineId: Long)

  @Transaction
  suspend fun restoreDeadline(deadline: DeadlineEntity): Long {
    return insertDeadline(deadline.copy(id = 0))
  }
}
