package com.example.data.repository

import com.example.data.local.Student
import com.example.data.local.StudentProfileDao
import kotlinx.coroutines.flow.Flow

class StudentProfileRepository(
    private val studentProfileDao: StudentProfileDao
) {
    val allStudents: Flow<List<Student>> = studentProfileDao.observeAll()

    fun studentsByNiveau(niveau: String): Flow<List<Student>> =
        studentProfileDao.observeByNiveau(niveau)

    fun searchStudents(query: String): Flow<List<Student>> =
        studentProfileDao.search(query.trim())

    suspend fun getById(id: Long): Student? =
        studentProfileDao.getById(id)

    suspend fun insert(student: Student): Long =
        studentProfileDao.insert(student)

    suspend fun update(student: Student) =
        studentProfileDao.update(student)

    suspend fun delete(student: Student) =
        studentProfileDao.delete(student)

    suspend fun deleteById(id: Long) =
        studentProfileDao.deleteById(id)
}
