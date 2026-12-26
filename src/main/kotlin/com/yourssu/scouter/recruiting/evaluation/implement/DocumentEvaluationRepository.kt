package com.yourssu.scouter.recruiting.evaluation.implement

interface DocumentEvaluationRepository {

    fun save(evaluation: DocumentEvaluation): DocumentEvaluation

    fun findByApplicantIdAndEvaluatorUserId(applicantId: Long, evaluatorUserId: Long): DocumentEvaluation?

    fun findAllByApplicantId(applicantId: Long): List<DocumentEvaluation>

    /** 제출된 서류 평가의 총점 평균을 지원자별로 반환한다. 제출된 평가가 없는 지원자는 포함되지 않는다. */
    fun findAverageSubmittedTotalScoreByApplicantIds(applicantIds: Collection<Long>): Map<Long, Double>

    fun existsBySectionIdIn(sectionIds: List<Long>): Boolean

    /** 주어진 지원자 중 해당 평가자가 평가를 제출한 지원자 ID를 반환한다. */
    fun findSubmittedApplicantIdsByEvaluatorUserId(evaluatorUserId: Long, applicantIds: Collection<Long>): Set<Long>

    fun deleteAllByApplicantId(applicantId: Long)

    fun deleteByApplicantIdAndEvaluatorUserId(applicantId: Long, evaluatorUserId: Long)
}
