package com.yourssu.scouter.recruiting.interviewQuestion.implement

interface AssignedQuestionRepository {

    fun findAllByApplicantId(applicantId: Long): List<AssignedQuestion>

    /** 주어진 지원자 중 개인 질문이 저장된 지원자 ID를 반환한다. */
    fun findApplicantIdsWithPersonalQuestion(applicantIds: Collection<Long>): Set<Long>

    fun replaceAll(applicantId: Long, questions: List<AssignedQuestion>): List<AssignedQuestion>

    fun deleteAllBySourceQuestionIdIn(sourceQuestionIds: List<Long>)

    fun deleteAllByApplicantId(applicantId: Long)
}
