package com.yourssu.scouter.recruiting.applicant.business

import com.yourssu.scouter.recruiting.applicant.implement.ApplicantRepository
import com.yourssu.scouter.recruiting.support.implement.PastSemesterPolicy
import com.yourssu.scouter.recruiting.applicant.business.dto.AdminApplicantAnswerDto
import com.yourssu.scouter.recruiting.applicant.implement.Applicant
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantAnswer
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantAnswerRepository
import com.yourssu.scouter.recruiting.comment.implement.DocumentCommentRepository
import com.yourssu.scouter.recruiting.evaluation.business.DocumentEvaluationService
import com.yourssu.scouter.recruiting.evaluation.business.InterviewEvaluationService
import com.yourssu.scouter.recruiting.interviewQuestion.implement.AssignedQuestionRepository
import com.yourssu.scouter.recruiting.rubric.implement.DocumentSection
import com.yourssu.scouter.recruiting.rubric.implement.DocumentSectionRepository
import com.yourssu.scouter.recruiting.schedule.implement.ScheduleRepository
import com.yourssu.scouter.recruiting.support.implement.exception.ApplicantAnswerNotFoundException
import com.yourssu.scouter.recruiting.support.implement.exception.ApplicantNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 어드민 화면 전용 지원자 작업. 기존 ApplicantService 와 REST API 의 동작은 그대로 두고 여기에만 새 경로를 둔다.
 *
 * 삭제는 DB 의 ON DELETE CASCADE 에 기대지 않고 직접 자식 행을 지운다.
 * document_evaluation, document_comment, assigned_question 은 prod(MySQL)와 local(H2)의 외래 키가 서로 다르다.
 * cascade 에 기대면 local 에서만 통과하고 prod 에서 다르게 동작한다.
 */
@Service
class AdminApplicantService(
    private val applicantRepository: ApplicantRepository,
    private val applicantAnswerRepository: ApplicantAnswerRepository,
    private val documentSectionRepository: DocumentSectionRepository,
    private val documentEvaluationService: DocumentEvaluationService,
    private val interviewEvaluationService: InterviewEvaluationService,
    private val documentCommentRepository: DocumentCommentRepository,
    private val scheduleRepository: ScheduleRepository,
    private val assignedQuestionRepository: AssignedQuestionRepository,
    private val pastSemesterPolicy: PastSemesterPolicy,
) {

    @Transactional(readOnly = true)
    fun readAnswers(applicantId: Long): List<AdminApplicantAnswerDto> {
        findApplicant(applicantId)

        return applicantAnswerRepository.findAllByApplicantId(applicantId).map(AdminApplicantAnswerDto::from)
    }

    @Transactional(readOnly = true)
    fun readSections(partId: Long): List<DocumentSection> {
        return documentSectionRepository.findAllByPartId(partId)
    }

    @Transactional
    fun addAnswer(applicantId: Long, question: String, answer: String, sectionId: Long?): AdminApplicantAnswerDto {
        validateEditable(applicantId)

        val written = applicantAnswerRepository.save(
            ApplicantAnswer(
                applicantId = applicantId,
                sectionId = sectionId,
                question = question,
                answer = answer,
            ),
        )

        return AdminApplicantAnswerDto.from(written)
    }

    @Transactional
    fun updateAnswer(answerId: Long, question: String, answer: String, sectionId: Long?): AdminApplicantAnswerDto {
        val target: ApplicantAnswer = findAnswer(answerId)
        validateEditable(target.applicantId)

        val written = applicantAnswerRepository.save(
            ApplicantAnswer(
                id = target.id,
                applicantId = target.applicantId,
                sectionId = sectionId,
                question = question,
                answer = answer,
            ),
        )

        return AdminApplicantAnswerDto.from(written)
    }

    @Transactional
    fun deleteAnswer(answerId: Long) {
        val target: ApplicantAnswer = findAnswer(answerId)
        validateEditable(target.applicantId)

        applicantAnswerRepository.deleteById(answerId)
    }

    private fun validateEditable(applicantId: Long) {
        pastSemesterPolicy.validateEditable(findApplicant(applicantId).applicationSemester)
    }

    private fun findApplicant(applicantId: Long): Applicant =
        applicantRepository.findById(applicantId) ?: throw ApplicantNotFoundException("지정한 지원자를 찾을 수 없습니다.")

    private fun findAnswer(answerId: Long): ApplicantAnswer =
        applicantAnswerRepository.findById(answerId)
            ?: throw ApplicantAnswerNotFoundException("지정한 지원서 답변을 찾을 수 없습니다.")

    /**
     * 지원자와 그 지원자를 참조하는 행을 모두 지운다. 자식부터 지워야 외래 키에 막히지 않는다.
     * 면접 평가를 지우면 평가가 하나도 남지 않은 면접 루브릭의 잠금도 함께 풀린다.
     * 보관 기간이 지났거나 파기 요청을 받은 개인정보를 지워야 하므로 과거 학기 지원자도 삭제할 수 있다.
     */
    @Transactional
    fun deleteWithRelatedData(applicantId: Long) {
        findApplicant(applicantId)

        interviewEvaluationService.deleteAllByApplicantIdAndUnlockRubrics(applicantId)
        documentEvaluationService.deleteAllByApplicantId(applicantId)
        documentCommentRepository.deleteAllByApplicantId(applicantId)
        scheduleRepository.deleteAllByApplicantId(applicantId)
        assignedQuestionRepository.deleteAllByApplicantId(applicantId)
        applicantAnswerRepository.deleteAllByApplicantId(applicantId)

        applicantRepository.deleteById(applicantId)
    }
}
