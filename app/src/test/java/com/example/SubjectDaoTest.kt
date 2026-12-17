package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SubjectDao
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectPhotoEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.WeakTopicEntity
import com.example.data.repository.SubjectRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubjectDaoTest {

  private lateinit var database: UniPlannerDatabase
  private lateinit var dao: SubjectDao
  private lateinit var repository: SubjectRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = UniPlannerDatabase.createInMemory(context)
    dao = database.subjectDao()
    repository = SubjectRepository(dao)
  }

  @After
  fun teardown() {
    database.close()
  }

  @Test
  fun insertUpdateAndQuerySubject() = runTest {
    val id = repository.saveSubject(
      code = "CS101",
      name = "Algorithms",
      paletteKey = "Periwinkle",
      iconKey = "Book",
      notes = "Review Big-O",
    )

    val list = dao.observeSubjectsWithDetails().first()
    assertEquals(1, list.size)
    assertEquals("CS101", list.first().subject.code)
    assertEquals("Algorithms", list.first().subject.name)
    assertEquals("Review Big-O", list.first().subject.notes)

    repository.saveSubject(
      existingId = id,
      code = "CS101",
      name = "Algorithms & Data Structures",
      paletteKey = "Mint",
      iconKey = "Tasks",
      notes = "Updated notes",
    )

    val updated = dao.getSubjectWithDetailsOnce(id)
    assertNotNull(updated)
    assertEquals("Algorithms & Data Structures", updated!!.subject.name)
    assertEquals("Mint", updated.subject.paletteKey)
    assertEquals("Updated notes", updated.subject.notes)
  }

  @Test
  fun weakTopicsAndPhotosPersistAndCascadeOnDelete() = runTest {
    val subjectId = dao.insertSubject(
      SubjectEntity(code = "MATH204", name = "Linear Algebra")
    )
    val topicId = dao.insertWeakTopic(
      WeakTopicEntity(subjectId = subjectId, title = "Eigenvalues", revised = false)
    )
    dao.insertPhoto(
      SubjectPhotoEntity(subjectId = subjectId, filePath = "/tmp/note1.jpg")
    )

    dao.setWeakTopicRevised(topicId, true)

    val details = dao.getSubjectWithDetailsOnce(subjectId)
    assertNotNull(details)
    assertEquals(1, details!!.weakTopics.size)
    assertTrue(details.weakTopics.first().revised)
    assertEquals(1, details.photos.size)

    dao.deleteSubjectById(subjectId)
    assertNull(dao.getSubjectWithDetailsOnce(subjectId))
    assertEquals(0, dao.getSubjectCount())
  }

  @Test
  fun deleteWithSnapshotAndUndoRestoresSubjectTopicsAndPhotos() = runTest {
    val subjectId = repository.saveSubject(
      code = "PHYS108",
      name = "Optics",
      paletteKey = "Mustard",
      iconKey = "Spark",
      notes = "Interference formulas",
    )
    repository.addWeakTopic(subjectId, "Diffraction")
    dao.insertPhoto(SubjectPhotoEntity(subjectId = subjectId, filePath = "/tmp/optics.jpg"))

    val snapshot = repository.deleteSubjectWithSnapshot(subjectId)
    assertNotNull(snapshot)
    assertEquals(0, dao.getSubjectCount())

    val restoredId = repository.restoreSubject(snapshot!!)
    val restored = dao.getSubjectWithDetailsOnce(restoredId)
    assertNotNull(restored)
    assertEquals("PHYS108", restored!!.subject.code)
    assertEquals("Optics", restored.subject.name)
    assertEquals(1, restored.weakTopics.size)
    assertEquals("Diffraction", restored.weakTopics.first().title)
    assertEquals(1, restored.photos.size)
    assertEquals("/tmp/optics.jpg", restored.photos.first().filePath)
  }
}
