package com.example.data.repository

import android.net.Uri
import com.example.data.local.PhotoStorage
import com.example.data.local.SubjectDao
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectPhotoEntity
import com.example.data.local.SubjectWithDetails
import com.example.data.local.WeakTopicEntity
import java.io.File
import kotlinx.coroutines.flow.Flow

class SubjectRepository(
  private val subjectDao: SubjectDao,
  private val photoStorage: PhotoStorage? = null,
) {
  fun observeSubjects(): Flow<List<SubjectWithDetails>> = subjectDao.observeSubjectsWithDetails()

  fun observeSubject(subjectId: Long): Flow<SubjectWithDetails?> =
    subjectDao.observeSubjectWithDetails(subjectId)

  suspend fun saveSubject(
    existingId: Long? = null,
    code: String,
    name: String,
    paletteKey: String,
    iconKey: String,
    notes: String,
  ): Long {
    val cleanCode = code.trim()
    val cleanName = name.trim()
    val cleanNotes = notes.trim()
    return if (existingId == null || existingId <= 0L) {
      subjectDao.insertSubject(
        SubjectEntity(
          code = cleanCode,
          name = cleanName,
          paletteKey = paletteKey,
          iconKey = iconKey,
          notes = cleanNotes,
        )
      )
    } else {
      val existing = subjectDao.getSubjectWithDetailsOnce(existingId)?.subject
      val updated = (existing ?: SubjectEntity(id = existingId, code = cleanCode, name = cleanName))
        .copy(
          code = cleanCode,
          name = cleanName,
          paletteKey = paletteKey,
          iconKey = iconKey,
          notes = cleanNotes,
        )
      subjectDao.updateSubject(updated)
      existingId
    }
  }

  suspend fun updateNotes(subjectId: Long, notes: String) {
    val existing = subjectDao.getSubjectWithDetailsOnce(subjectId)?.subject ?: return
    subjectDao.updateSubject(existing.copy(notes = notes))
  }

  suspend fun deleteSubjectWithSnapshot(subjectId: Long): SubjectWithDetails? {
    val snapshot = subjectDao.getSubjectWithDetailsOnce(subjectId) ?: return null
    subjectDao.deleteSubjectById(subjectId)
    return snapshot
  }

  suspend fun restoreSubject(snapshot: SubjectWithDetails): Long {
    return subjectDao.restoreSubjectWithDetails(snapshot)
  }

  suspend fun discardDeletedPhotos(snapshot: SubjectWithDetails) {
    val storage = photoStorage ?: return
    snapshot.photos.forEach { photo ->
      storage.deletePhotoFile(photo.filePath)
    }
  }

  suspend fun addWeakTopic(subjectId: Long, title: String): Long {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return -1L
    return subjectDao.insertWeakTopic(
      WeakTopicEntity(
        subjectId = subjectId,
        title = trimmed,
        revised = false,
      )
    )
  }

  suspend fun setWeakTopicRevised(topicId: Long, revised: Boolean) {
    subjectDao.setWeakTopicRevised(topicId, revised)
  }

  suspend fun deleteWeakTopic(topicId: Long) {
    subjectDao.deleteWeakTopicById(topicId)
  }

  suspend fun addPhotoFromPickerUri(subjectId: Long, uri: Uri): Boolean {
    val storage = photoStorage ?: return false
    val savedPath = storage.copyUriToInternalStorage(uri) ?: return false
    subjectDao.insertPhoto(
      SubjectPhotoEntity(
        subjectId = subjectId,
        filePath = savedPath,
      )
    )
    return true
  }

  fun prepareCameraCapture(): Pair<File, Uri>? {
    return photoStorage?.createCameraTempDestination()
  }

  suspend fun saveCapturedPhoto(subjectId: Long, tempFile: File): Boolean {
    val storage = photoStorage ?: return false
    val savedPath = storage.promoteCameraFileToInternalStorage(tempFile) ?: return false
    subjectDao.insertPhoto(
      SubjectPhotoEntity(
        subjectId = subjectId,
        filePath = savedPath,
      )
    )
    return true
  }

  suspend fun deletePhoto(photo: SubjectPhotoEntity) {
    subjectDao.deletePhotoById(photo.id)
    photoStorage?.deletePhotoFile(photo.filePath)
  }
}
