package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "subjects")
data class SubjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val code: String,
  val name: String,
  val paletteKey: String = "Periwinkle",
  val iconKey: String = "Book",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "weak_topics",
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
data class WeakTopicEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val title: String,
  val revised: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "subject_photos",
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
data class SubjectPhotoEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val filePath: String,
  val caption: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

data class SubjectWithDetails(
  @Embedded val subject: SubjectEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "subjectId",
  )
  val weakTopics: List<WeakTopicEntity>,
  @Relation(
    parentColumn = "id",
    entityColumn = "subjectId",
  )
  val photos: List<SubjectPhotoEntity>,
)
