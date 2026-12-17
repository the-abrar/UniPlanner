package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
  @Transaction
  @Query("SELECT * FROM subjects ORDER BY createdAt DESC, id DESC")
  fun observeSubjectsWithDetails(): Flow<List<SubjectWithDetails>>

  @Transaction
  @Query("SELECT * FROM subjects WHERE id = :subjectId")
  fun observeSubjectWithDetails(subjectId: Long): Flow<SubjectWithDetails?>

  @Transaction
  @Query("SELECT * FROM subjects WHERE id = :subjectId")
  suspend fun getSubjectWithDetailsOnce(subjectId: Long): SubjectWithDetails?

  @Query("SELECT COUNT(*) FROM subjects")
  suspend fun getSubjectCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSubject(subject: SubjectEntity): Long

  @Update
  suspend fun updateSubject(subject: SubjectEntity)

  @Query("DELETE FROM subjects WHERE id = :subjectId")
  suspend fun deleteSubjectById(subjectId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWeakTopic(topic: WeakTopicEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWeakTopics(topics: List<WeakTopicEntity>)

  @Query("UPDATE weak_topics SET revised = :revised WHERE id = :topicId")
  suspend fun setWeakTopicRevised(topicId: Long, revised: Boolean)

  @Query("DELETE FROM weak_topics WHERE id = :topicId")
  suspend fun deleteWeakTopicById(topicId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPhoto(photo: SubjectPhotoEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPhotos(photos: List<SubjectPhotoEntity>)

  @Query("DELETE FROM subject_photos WHERE id = :photoId")
  suspend fun deletePhotoById(photoId: Long)

  @Transaction
  suspend fun restoreSubjectWithDetails(snapshot: SubjectWithDetails): Long {
    val restoredSubjectId = insertSubject(snapshot.subject.copy(id = 0))
    if (snapshot.weakTopics.isNotEmpty()) {
      insertWeakTopics(
        snapshot.weakTopics.map { it.copy(id = 0, subjectId = restoredSubjectId) }
      )
    }
    if (snapshot.photos.isNotEmpty()) {
      insertPhotos(
        snapshot.photos.map { it.copy(id = 0, subjectId = restoredSubjectId) }
      )
    }
    return restoredSubjectId
  }
}
