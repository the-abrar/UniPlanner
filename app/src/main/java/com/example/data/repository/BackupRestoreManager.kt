package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.DeadlineEntity
import com.example.data.local.StudyAiEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectPhotoEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.WeakTopicEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupRestoreManager(
  private val context: Context,
  private val database: UniPlannerDatabase = UniPlannerDatabase.getInstance(context),
) {
  private val photosDir = File(context.filesDir, "subject_photos").apply { mkdirs() }

  suspend fun exportBackup(outStream: OutputStream): Result<Int> = withContext(Dispatchers.IO) {
    try {
      val subjectDao = database.subjectDao()
      val deadlineDao = database.deadlineDao()
      val studyAiDao = database.studyAiDao()

      val subjectsWithDetails = subjectDao.observeSubjectsWithDetails().first()
      val deadlinesWithSubject = deadlineDao.observeDeadlinesWithSubject().first()
      val studyAiResults = studyAiDao.observeAllStudyAi().first()

      val rootJson = JSONObject()
      rootJson.put("version", 2)
      rootJson.put("exportedAt", System.currentTimeMillis())

      val subjectsArray = JSONArray()
      val weakTopicsArray = JSONArray()
      val photosArray = JSONArray()

      for (item in subjectsWithDetails) {
        val sub = item.subject
        val sJson = JSONObject().apply {
          put("id", sub.id)
          put("code", sub.code)
          put("name", sub.name)
          put("paletteKey", sub.paletteKey)
          put("iconKey", sub.iconKey)
          put("notes", sub.notes)
          put("createdAt", sub.createdAt)
        }
        subjectsArray.put(sJson)

        for (wt in item.weakTopics) {
          val wtJson = JSONObject().apply {
            put("id", wt.id)
            put("subjectId", wt.subjectId)
            put("title", wt.title)
            put("revised", wt.revised)
            put("createdAt", wt.createdAt)
          }
          weakTopicsArray.put(wtJson)
        }

        for (ph in item.photos) {
          val file = File(ph.filePath)
          val fileName = file.name
          val phJson = JSONObject().apply {
            put("id", ph.id)
            put("subjectId", ph.subjectId)
            put("fileName", fileName)
            put("caption", ph.caption)
            put("createdAt", ph.createdAt)
          }
          photosArray.put(phJson)
        }
      }

      val deadlinesArray = JSONArray()
      for (item in deadlinesWithSubject) {
        val d = item.deadline
        val dJson = JSONObject().apply {
          put("id", d.id)
          put("title", d.title)
          put("subjectId", d.subjectId)
          put("typeKey", d.typeKey)
          put("dueDateEpochMillis", d.dueDateEpochMillis)
          put("priorityKey", d.priorityKey)
          put("isCompleted", d.isCompleted)
          put("createdAt", d.createdAt)
        }
        deadlinesArray.put(dJson)
      }

      val studyAiArray = JSONArray()
      for (ai in studyAiResults) {
        val aiJson = JSONObject().apply {
          put("id", ai.id)
          put("subjectId", ai.subjectId)
          put("fileName", ai.fileName)
          put("summary", ai.summary)
          put("keyPointsJson", ai.keyPointsJson)
          put("formulasJson", ai.formulasJson)
          put("quizJson", ai.quizJson)
          put("likelyExamPointsJson", ai.likelyExamPointsJson)
          put("pageReferencesJson", ai.pageReferencesJson)
          put("flashcardsJson", ai.flashcardsJson)
          put("quizScoreHistoryJson", ai.quizScoreHistoryJson)
          put("flashcardStatusJson", ai.flashcardStatusJson)
          put("createdAt", ai.createdAt)
        }
        studyAiArray.put(aiJson)
      }

      rootJson.put("subjects", subjectsArray)
      rootJson.put("weakTopics", weakTopicsArray)
      rootJson.put("photos", photosArray)
      rootJson.put("deadlines", deadlinesArray)
      rootJson.put("studyAiResults", studyAiArray)

      ZipOutputStream(outStream).use { zipOut ->
        // 1. Write backup.json
        val jsonBytes = rootJson.toString(2).toByteArray(Charsets.UTF_8)
        zipOut.putNextEntry(ZipEntry("backup.json"))
        zipOut.write(jsonBytes)
        zipOut.closeEntry()

        // 2. Write photo files
        for (item in subjectsWithDetails) {
          for (ph in item.photos) {
            val file = File(ph.filePath)
            if (file.exists() && file.isFile) {
              zipOut.putNextEntry(ZipEntry("photos/${file.name}"))
              FileInputStream(file).use { fIn ->
                fIn.copyTo(zipOut)
              }
              zipOut.closeEntry()
            }
          }
        }
      }

      val totalExported = subjectsWithDetails.size + deadlinesWithSubject.size + studyAiResults.size
      Result.success(totalExported)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun exportBackupToUri(targetUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
    try {
      val outStream = context.contentResolver.openOutputStream(targetUri)
        ?: return@withContext Result.failure(Exception("Cannot open destination URI"))
      outStream.use { exportBackup(it) }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun restoreBackup(inStream: InputStream): Result<Int> = withContext(Dispatchers.IO) {
    try {
      var jsonString: String? = null
      val photoFilesRestored = mutableListOf<String>()

      ZipInputStream(inStream).use { zipIn ->
        var entry = zipIn.nextEntry
        while (entry != null) {
          if (entry.name == "backup.json") {
            jsonString = zipIn.reader(Charsets.UTF_8).readText()
          } else if (entry.name.startsWith("photos/") && !entry.isDirectory) {
            val fileName = entry.name.substringAfter("photos/")
            if (fileName.isNotEmpty()) {
              val destFile = File(photosDir, fileName)
              FileOutputStream(destFile).use { fOut ->
                zipIn.copyTo(fOut)
              }
              photoFilesRestored.add(destFile.absolutePath)
            }
          }
          zipIn.closeEntry()
          entry = zipIn.nextEntry
        }
      }

      if (jsonString.isNullOrBlank()) {
        return@withContext Result.failure(Exception("Invalid backup: missing backup.json"))
      }

      val rootJson = JSONObject(jsonString)
      val subjectsArray = rootJson.optJSONArray("subjects") ?: JSONArray()
      val weakTopicsArray = rootJson.optJSONArray("weakTopics") ?: JSONArray()
      val photosArray = rootJson.optJSONArray("photos") ?: JSONArray()
      val deadlinesArray = rootJson.optJSONArray("deadlines") ?: JSONArray()
      val studyAiArray = rootJson.optJSONArray("studyAiResults") ?: JSONArray()

      val subjectDao = database.subjectDao()
      val deadlineDao = database.deadlineDao()
      val studyAiDao = database.studyAiDao()

      var restoredCount = 0

      // Map old subject ID to new subject ID
      val idMap = mutableMapOf<Long, Long>()

      for (i in 0 until subjectsArray.length()) {
        val sJson = subjectsArray.getJSONObject(i)
        val oldId = sJson.getLong("id")
        val entity = SubjectEntity(
          code = sJson.getString("code"),
          name = sJson.getString("name"),
          paletteKey = sJson.optString("paletteKey", "Periwinkle"),
          iconKey = sJson.optString("iconKey", "Book"),
          notes = sJson.optString("notes", ""),
          createdAt = sJson.optLong("createdAt", sJson.optLong("createdAtEpochMillis", System.currentTimeMillis())),
        )
        val newId = subjectDao.insertSubject(entity)
        idMap[oldId] = newId
        restoredCount++
      }

      for (i in 0 until weakTopicsArray.length()) {
        val wtJson = weakTopicsArray.getJSONObject(i)
        val oldSubId = wtJson.getLong("subjectId")
        val newSubId = idMap[oldSubId] ?: continue
        val wtEntity = WeakTopicEntity(
          subjectId = newSubId,
          title = wtJson.getString("title"),
          revised = wtJson.optBoolean("revised", false),
          createdAt = wtJson.optLong("createdAt", wtJson.optLong("createdAtEpochMillis", System.currentTimeMillis())),
        )
        subjectDao.insertWeakTopic(wtEntity)
      }

      for (i in 0 until photosArray.length()) {
        val phJson = photosArray.getJSONObject(i)
        val oldSubId = phJson.getLong("subjectId")
        val newSubId = idMap[oldSubId] ?: continue
        val fileName = phJson.getString("fileName")
        val filePath = File(photosDir, fileName).absolutePath
        val phEntity = SubjectPhotoEntity(
          subjectId = newSubId,
          filePath = filePath,
          caption = phJson.optString("caption", ""),
          createdAt = phJson.optLong("createdAt", phJson.optLong("capturedAtEpochMillis", System.currentTimeMillis())),
        )
        subjectDao.insertPhoto(phEntity)
      }

      for (i in 0 until deadlinesArray.length()) {
        val dJson = deadlinesArray.getJSONObject(i)
        val oldSubId = dJson.getLong("subjectId")
        val newSubId = idMap[oldSubId] ?: idMap.values.firstOrNull() ?: continue
        val dEntity = DeadlineEntity(
          title = dJson.getString("title"),
          subjectId = newSubId,
          typeKey = dJson.optString("typeKey", "Assignment"),
          dueDateEpochMillis = dJson.getLong("dueDateEpochMillis"),
          priorityKey = dJson.optString("priorityKey", "Medium"),
          isCompleted = dJson.optBoolean("isCompleted", false),
          createdAt = dJson.optLong("createdAt", dJson.optLong("createdAtEpochMillis", System.currentTimeMillis())),
        )
        deadlineDao.insertDeadline(dEntity)
        restoredCount++
      }

      for (i in 0 until studyAiArray.length()) {
        val aiJson = studyAiArray.getJSONObject(i)
        val oldSubId = aiJson.getLong("subjectId")
        val newSubId = idMap[oldSubId] ?: idMap.values.firstOrNull() ?: continue
        val aiEntity = StudyAiEntity(
          subjectId = newSubId,
          fileName = aiJson.getString("fileName"),
          summary = aiJson.optString("summary", ""),
          keyPointsJson = aiJson.optString("keyPointsJson", "[]"),
          formulasJson = aiJson.optString("formulasJson", "[]"),
          quizJson = aiJson.optString("quizJson", "[]"),
          likelyExamPointsJson = aiJson.optString("likelyExamPointsJson", "[]"),
          pageReferencesJson = aiJson.optString("pageReferencesJson", "[]"),
          flashcardsJson = aiJson.optString("flashcardsJson", "[]"),
          quizScoreHistoryJson = aiJson.optString("quizScoreHistoryJson", "[]"),
          flashcardStatusJson = aiJson.optString("flashcardStatusJson", "{}"),
          createdAt = aiJson.optLong("createdAt", System.currentTimeMillis()),
        )
        studyAiDao.insertStudyAi(aiEntity)
        restoredCount++
      }

      Result.success(restoredCount)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun importBackupFromUri(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
    try {
      val inStream = context.contentResolver.openInputStream(sourceUri)
        ?: return@withContext Result.failure(Exception("Cannot open source URI"))
      inStream.use { restoreBackup(it) }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
