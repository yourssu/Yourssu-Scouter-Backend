package com.yourssu.scouter.recruiting.interviewQuestion.storage

import com.yourssu.scouter.recruiting.interviewQuestion.implement.AssignedQuestionCategory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface JpaAssignedQuestionRepository : JpaRepository<AssignedQuestionEntity, Long> {

    fun findAllByApplicantId(applicantId: Long): List<AssignedQuestionEntity>

    fun findAllBySourceQuestionIdIn(sourceQuestionIds: List<Long>): List<AssignedQuestionEntity>

    @Query("""
        SELECT DISTINCT q.applicantId
        FROM AssignedQuestionEntity q
        WHERE q.applicantId IN :applicantIds AND q.category = :category
    """)
    fun findApplicantIdsByCategory(applicantIds: Collection<Long>, category: AssignedQuestionCategory): List<Long>

    fun deleteAllByApplicantId(applicantId: Long)

    fun deleteAllByIdIn(ids: List<Long>)
}
