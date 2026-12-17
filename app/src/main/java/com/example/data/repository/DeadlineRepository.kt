package com.example.data.repository

import com.example.data.local.DeadlineDao
import com.example.data.local.DeadlineEntity
import com.example.data.local.DeadlineWithSubject
import kotlinx.coroutines.flow.Flow

class DeadlineRepository(private val deadlineDao: DeadlineDao) {
  fun observeDeadlines(): Flow<List<DeadlineWithSubject>> = deadlineDao.observeDeadlinesWithSubject()

  suspend fun saveDeadline(
    existingId: Long? = null,
    title: String,
    subjectId: Long,
    typeKey: String,
    dueDateEpochMillis: Long,
    priorityKey: String,
  ): Long {
    val cleanTitle = title.trim()
    if (existingId == null || existingId <= 0L) {
      return deadlineDao.insertDeadline(
        DeadlineEntity(
          title = cleanTitle,
          subjectId = subjectId,
          typeKey = typeKey,
          dueDateEpochMillis = dueDateEpochMillis,
          priorityKey = priorityKey,
          isCompleted = false,
        )
      )
    } else {
      val existing = deadlineDao.getDeadlineWithSubjectOnce(existingId)?.deadline
      val updated = (existing ?: DeadlineEntity(id = existingId, title = cleanTitle, subjectId = subjectId, dueDateEpochMillis = dueDateEpochMillis))
        .copy(
          title = cleanTitle,
          subjectId = subjectId,
          typeKey = typeKey,
          dueDateEpochMillis = dueDateEpochMillis,
          priorityKey = priorityKey,
        )
      deadlineDao.updateDeadline(updated)
      return existingId
    }
  }

  suspend fun setCompleted(deadlineId: Long, completed: Boolean) {
    deadlineDao.setDeadlineCompleted(deadlineId, completed)
  }

  suspend fun deleteDeadlineWithSnapshot(deadlineId: Long): DeadlineEntity? {
    val snapshot = deadlineDao.getDeadlineWithSubjectOnce(deadlineId)?.deadline ?: return null
    deadlineDao.deleteDeadlineById(deadlineId)
    return snapshot
  }

  suspend fun restoreDeadline(deadline: DeadlineEntity): Long {
    return deadlineDao.restoreDeadline(deadline)
  }
}
