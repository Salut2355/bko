package com.example

import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.Student
import com.example.data.repository.StudentProfileRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StudentRoomTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: StudentProfileRepository

    @Before
    fun setup() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StudentProfileRepository(database.studentProfileDao())
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `student entity crud and filtered queries work correctly`() = runBlocking {
        val insertedId = repository.insert(
            Student(
                nom = "Koné",
                prenom = "Awa",
                dateNaissance = "2014-05-12",
                niveauScolaire = "CM2"
            )
        )
        repository.insert(
            Student(
                nom = "Bamba",
                prenom = "Karim",
                dateNaissance = "2012-11-03",
                niveauScolaire = "6e"
            )
        )

        val all = repository.allStudents.first()
        assertEquals(2, all.size)
        assertEquals("Bamba", all[0].nom)
        assertEquals("Koné", all[1].nom)

        val loaded = repository.getById(insertedId)
        assertNotNull(loaded)
        assertEquals("Awa", loaded?.prenom)
        assertEquals("2014-05-12", loaded?.dateNaissance)
        assertEquals("CM2", loaded?.niveauScolaire)

        val cm2List = repository.studentsByNiveau("CM2").first()
        assertEquals(1, cm2List.size)
        assertEquals("Koné", cm2List[0].nom)

        val searchResult = repository.searchStudents("Karim").first()
        assertEquals(1, searchResult.size)
        assertEquals("6e", searchResult[0].niveauScolaire)

        repository.update(loaded!!.copy(niveauScolaire = "6e"))
        assertEquals("6e", repository.getById(insertedId)?.niveauScolaire)

        repository.deleteById(insertedId)
        assertNull(repository.getById(insertedId))
        assertEquals(1, repository.allStudents.first().size)
    }
}
