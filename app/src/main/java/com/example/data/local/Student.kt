package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "student_profiles")
data class Student(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val nom: String,
    val prenom: String,
    val dateNaissance: String,
    val niveauScolaire: String
)

@Dao
interface StudentProfileDao {
    @Query("SELECT * FROM student_profiles ORDER BY nom COLLATE NOCASE ASC, prenom COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Student>>

    @Query("SELECT * FROM student_profiles WHERE niveauScolaire = :niveau ORDER BY nom COLLATE NOCASE ASC, prenom COLLATE NOCASE ASC")
    fun observeByNiveau(niveau: String): Flow<List<Student>>

    @Query(
        """
        SELECT * FROM student_profiles
        WHERE nom LIKE '%' || :query || '%'
           OR prenom LIKE '%' || :query || '%'
           OR niveauScolaire LIKE '%' || :query || '%'
        ORDER BY nom COLLATE NOCASE ASC, prenom COLLATE NOCASE ASC
        """
    )
    fun search(query: String): Flow<List<Student>>

    @Query("SELECT * FROM student_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Student?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(student: Student): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(students: List<Student>)

    @Update
    suspend fun update(student: Student)

    @Delete
    suspend fun delete(student: Student)

    @Query("DELETE FROM student_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM student_profiles")
    suspend fun clearAll()
}
