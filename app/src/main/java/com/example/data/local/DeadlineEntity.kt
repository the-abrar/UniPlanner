package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
  tableName = "deadlines",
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
data class DeadlineEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val subjectId: Long,
  val typeKey: String = "Assignment", // TMA, Lab, Assignment, Exam
  val dueDateEpochMillis: Long,
  val priorityKey: String = "Medium", // High, Medium, Low
  val isCompleted: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

data class DeadlineWithSubject(
  @Embedded val deadline: DeadlineEntity,
  @Relation(
    parentColumn = "subjectId",
    entityColumn = "id",
  )
  val subject: SubjectEntity?,
)
