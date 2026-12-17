package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PhotoStorage(private val context: Context) {
  private val photosDir: File
    get() = File(context.filesDir, "subject_photos").apply { mkdirs() }

  private val cameraCacheDir: File
    get() = File(context.cacheDir, "camera_captures").apply { mkdirs() }

  fun createCameraTempDestination(): Pair<File, Uri> {
    val file = File(cameraCacheDir, "capture_${UUID.randomUUID()}.jpg")
    val authority = "${context.packageName}.fileprovider"
    val uri = FileProvider.getUriForFile(context, authority, file)
    return file to uri
  }

  suspend fun copyUriToInternalStorage(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      val dest = File(photosDir, "photo_${UUID.randomUUID()}.jpg")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(dest).use { output ->
          input.copyTo(output)
        }
      } ?: return@withContext null
      dest.absolutePath
    }.getOrNull()
  }

  suspend fun promoteCameraFileToInternalStorage(tempFile: File): String? = withContext(Dispatchers.IO) {
    runCatching {
      if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
      val dest = File(photosDir, "photo_${UUID.randomUUID()}.jpg")
      tempFile.copyTo(dest, overwrite = true)
      tempFile.delete()
      dest.absolutePath
    }.getOrNull()
  }

  suspend fun deletePhotoFile(path: String) = withContext(Dispatchers.IO) {
    runCatching {
      val file = File(path)
      if (file.exists()) file.delete()
    }
  }
}
