package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
  tableName = "study_ai_results",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["subjectId"])],
)
data class StudyAiEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val fileName: String,
  val summary: String,
  val keyPointsJson: String, // JSON array string
  val formulasJson: String, // JSON array string
  val quizJson: String, // JSON array string of quiz questions
  val likelyExamPointsJson: String = "[]", // JSON array of likely exam points
  val pageReferencesJson: String = "[]", // JSON array of page references
  val flashcardsJson: String = "[]", // JSON array of {front, back, pageRef}
  val quizScoreHistoryJson: String = "[]", // JSON array of {score, total, timestamp}
  val flashcardStatusJson: String = "{}", // JSON object mapping card index -> "know" / "revise"
  val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface StudyAiDao {
  @Query("SELECT * FROM study_ai_results ORDER BY createdAt DESC")
  fun observeAllStudyAi(): Flow<List<StudyAiEntity>>

  @Query("SELECT * FROM study_ai_results WHERE subjectId = :subjectId ORDER BY createdAt DESC")
  fun observeStudyAiForSubject(subjectId: Long): Flow<List<StudyAiEntity>>

  @Query("SELECT * FROM study_ai_results WHERE id = :id LIMIT 1")
  suspend fun getStudyAiById(id: Long): StudyAiEntity?

  @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertStudyAi(entity: StudyAiEntity): Long

  @Query("UPDATE study_ai_results SET fileName = :newName WHERE id = :id")
  suspend fun renameStudyAi(id: Long, newName: String)

  @Query("UPDATE study_ai_results SET quizScoreHistoryJson = :historyJson WHERE id = :id")
  suspend fun updateQuizScoreHistory(id: Long, historyJson: String)

  @Query("UPDATE study_ai_results SET flashcardStatusJson = :statusJson WHERE id = :id")
  suspend fun updateFlashcardStatus(id: Long, statusJson: String)

  @Query("DELETE FROM study_ai_results WHERE id = :id")
  suspend fun deleteStudyAiById(id: Long)
}
