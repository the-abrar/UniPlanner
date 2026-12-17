package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "uni_mails")
data class UniMailEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val courseCode: String,
  val typeKey: String, // TMA, CAT, Lab, Practical, DaySchool, Class, Tutorial, Viva, Exam
  val dueDateEpochMillis: Long,
  val venue: String = "",
  val zoomLink: String = "",
  val sender: String,
  val status: String, // AutoAdded, NeedsReview, Cancelled, Postponed
  val originalUid: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface UniMailDao {
  @Query("SELECT * FROM uni_mails ORDER BY dueDateEpochMillis ASC")
  fun observeAllMails(): Flow<List<UniMailEntity>>

  @Query("SELECT * FROM uni_mails WHERE status = 'NeedsReview' ORDER BY dueDateEpochMillis ASC")
  fun observeNeedsReviewMails(): Flow<List<UniMailEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMail(mail: UniMailEntity): Long

  @Query("UPDATE uni_mails SET status = :status WHERE id = :mailId")
  suspend fun updateStatus(mailId: Long, status: String)

  @Query("UPDATE uni_mails SET title = :title, dueDateEpochMillis = :dueDate, status = 'Postponed' WHERE courseCode = :code AND typeKey = :typeKey")
  suspend fun updateEventByCourseAndType(code: String, typeKey: String, title: String, dueDate: Long)

  @Query("DELETE FROM uni_mails WHERE id = :mailId")
  suspend fun deleteMailById(mailId: Long)

  @Query("DELETE FROM uni_mails")
  suspend fun deleteAllMails()
}
