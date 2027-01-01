package com.yourssu.scouter.recruiting.applicant.business

import com.yourssu.scouter.recruiting.support.implement.PastSemesterPolicy
import com.yourssu.scouter.recruiting.applicant.business.dto.UpdateApplicantCommand

import com.yourssu.scouter.recruiting.applicant.business.dto.CreateApplicantCommand

import com.yourssu.scouter.recruiting.applicant.business.dto.ApplicantDto

import com.yourssu.scouter.recruiting.applicant.business.dto.ApplicantAnswerDto

import com.yourssu.scouter.recruiting.applicant.implement.Applicant
import java.time.ZoneOffset
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantAnswerReader
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantReader
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantRepository
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantSearchCondition
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantSort
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantState
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantWriter
import com.yourssu.scouter.recruiting.applicant.implement.MyEvaluationStatus
import com.yourssu.scouter.recruiting.applicant.implement.StageStatuses
import com.yourssu.scouter.recruiting.evaluation.implement.DocumentEvaluationRepository
import com.yourssu.scouter.recruiting.evaluation.implement.FinalEvaluationRepository
import com.yourssu.scouter.recruiting.applicant.implement.AssignmentEvaluationValidator
import com.yourssu.scouter.masterdata.department.implement.Department
import com.yourssu.scouter.masterdata.department.implement.DepartmentReader
import com.yourssu.scouter.masterdata.part.implement.Part
import com.yourssu.scouter.masterdata.part.implement.PartReader
import com.yourssu.scouter.masterdata.semester.implement.Semester
import com.yourssu.scouter.masterdata.semester.implement.SemesterReader
import com.yourssu.scouter.recruiting.evaluation.implement.DocumentEvaluation
import com.yourssu.scouter.recruiting.evaluation.implement.DocumentEvaluationReader
import com.yourssu.scouter.recruiting.evaluation.implement.FinalEvaluation
import com.yourssu.scouter.recruiting.evaluation.implement.FinalEvaluationReader
import com.yourssu.scouter.recruiting.interviewQuestion.implement.AssignedQuestionRepository
import com.yourssu.scouter.recruiting.interviewQuestion.implement.QuestionCategory
import com.yourssu.scouter.recruiting.interviewQuestion.implement.QuestionRepository
import com.yourssu.scouter.recruiting.support.business.utils.ApplicantStateConverter
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class ApplicantService(
    private val applicantWriter: ApplicantWriter,
    private val applicantReader: ApplicantReader,
    private val applicantRepository: ApplicantRepository,
    private val applicantAnswerReader: ApplicantAnswerReader,
    private val departmentReader: DepartmentReader,
    private val partReader: PartReader,
    private val semesterReader: SemesterReader,
    private val documentEvaluationReader: DocumentEvaluationReader,
    private val finalEvaluationReader: FinalEvaluationReader,
    private val assignmentEvaluationValidator: AssignmentEvaluationValidator,
    private val documentEvaluationRepository: DocumentEvaluationRepository,
    private val finalEvaluationRepository: FinalEvaluationRepository,
    private val assignedQuestionRepository: AssignedQuestionRepository,
    private val questionRepository: QuestionRepository,
    private val pastSemesterPolicy: PastSemesterPolicy,
) {

    @Transactional
    fun completeInterview(applicantId: Long) {
        val applicant = applicantReader.readById(applicantId)
        pastSemesterPolicy.validateEditable(applicant.applicationSemester)

        applicantWriter.write(applicant.completeInterview(Instant.now()))
    }

    fun create(command: CreateApplicantCommand): Long {
        val department: Department = departmentReader.readById(command.departmentId)
        val part: Part = partReader.readById(command.partId)
        val applicationSemester: Semester = semesterReader.readById(command.applicationSemesterId)

        val toWriteApplicant: Applicant = command.toDomain(department, part, applicationSemester)
        val writtenApplicant: Applicant = applicantWriter.write(toWriteApplicant)

        return writtenApplicant.id!!
    }

    fun readById(applicantId: Long, viewerUserId: Long? = null): ApplicantDto {
        val applicant: Applicant = applicantReader.readById(applicantId)

        val dto = ApplicantDto.from(applicant).copy(
            documentAverageScore = averageSubmittedDocumentScore(documentEvaluationReader.readAllByApplicantId(applicantId)),
            interviewAverageScore = averageSubmittedInterviewScore(finalEvaluationReader.readAllByApplicantId(applicantId)),
        )

        return withStatuses(listOf(applicant), listOf(dto), viewerUserId).single()
    }

    fun readAnswersByApplicantId(applicantId: Long): List<ApplicantAnswerDto> {
        applicantReader.readById(applicantId)

        return applicantAnswerReader.readAllByApplicantId(applicantId).map(ApplicantAnswerDto::from)
    }

    @Transactional(readOnly = true)
    fun readAllByFilters(
        scope: ApplicantAccessScope,
        name: String?,
        states: List<String>?,
        semesterId: Long?,
        partId: Long?,
        sort: ApplicantSort = ApplicantSort.DEFAULT,
        viewerUserId: Long? = null,
    ): List<ApplicantDto> {
        val applicants = applicantRepository.search(
            ApplicantSearchCondition(
                name = name?.ifEmpty { null },
                states = states?.ifEmpty { null }?.map(ApplicantStateConverter::convertToEnum)?.toSet(),
                semesterIds = readableSemesterIds(scope, semesterId),
                partIds = readablePartIds(scope, partId),
            ),
        )

        val orderedApplicants = when (sort) {
            ApplicantSort.SEMESTER_DESC -> applicants.sortedByDescending { it.applicationSemester }
            else -> applicants.sorted()
        }

        val applicantIds = orderedApplicants.mapNotNull { it.id }
        val documentAverages = documentEvaluationReader.readAverageSubmittedTotalScoreByApplicantIds(applicantIds)
        val interviewAverages = finalEvaluationReader.readAverageSubmittedScoreByApplicantIds(applicantIds)

        val dtos = orderedApplicants.map { applicant ->
            ApplicantDto.from(applicant).copy(
                documentAverageScore = documentAverages[applicant.id],
                interviewAverageScore = interviewAverages[applicant.id],
            )
        }

        val statusDtos = withStatuses(orderedApplicants, dtos, viewerUserId)

        return when (sort) {
            ApplicantSort.DOCUMENT_SCORE_DESC -> statusDtos.sortedByDescending { it.documentAverageScore ?: Double.NEGATIVE_INFINITY }
            ApplicantSort.DOCUMENT_SCORE_ASC -> statusDtos.sortedBy { it.documentAverageScore ?: Double.POSITIVE_INFINITY }
            else -> statusDtos
        }
    }

    private fun readableSemesterIds(scope: ApplicantAccessScope, semesterId: Long?): Set<Long>? {
        val requested = semesterId?.let { listOf(semesterReader.readById(it)) }
        if (scope.isPrivileged) {
            return requested?.toIds()
        }

        return (requested ?: semesterReader.readAll()).filterNot { pastSemesterPolicy.isPast(it) }.toIds()
    }

    private fun List<Semester>.toIds(): Set<Long> = map { it.id!! }.toSet()

    private fun readablePartIds(scope: ApplicantAccessScope, partId: Long?): Set<Long>? {
        val requested = partId?.let { setOf(partReader.readById(it).id!!) }
        if (scope.isPrivileged) {
            return requested
        }

        return requested?.intersect(scope.memberPartIds) ?: scope.memberPartIds
    }

    /** 탭별 상태와 조회자의 평가 상태를 채운다. 평균 점수가 있으면 제출된 평가가 1건 이상 있다는 뜻이다. */
    private fun withStatuses(
        applicants: List<Applicant>,
        dtos: List<ApplicantDto>,
        viewerUserId: Long?,
    ): List<ApplicantDto> {
        val applicantIds = applicants.mapNotNull { it.id }
        val myDocumentIds = viewerUserId?.let {
            documentEvaluationRepository.findSubmittedApplicantIdsByEvaluatorUserId(it, applicantIds)
        }
        val myInterviewIds = viewerUserId?.let {
            finalEvaluationRepository.findSubmittedApplicantIdsByEvaluatorUserId(it, applicantIds)
        }

        val questionnaireReadyIds = findQuestionnaireReadyIds(applicants)

        return applicants.zip(dtos) { applicant, dto ->
            dto.copy(
                stageStatuses = StageStatuses.of(
                    state = applicant.state,
                    hasAssignment = applicant.part.hasAssignment,
                    isInInterviewStage = applicant.isInInterviewStage(),
                    hasSubmittedDocumentEvaluation = dto.documentAverageScore != null,
                    interviewCompleted = applicant.interviewCompletedAt != null,
                    hasSubmittedInterviewEvaluation = dto.interviewAverageScore != null,
                ),
                myDocumentEvaluationStatus = myDocumentIds?.let { MyEvaluationStatus.of(dto.id in it) },
                myInterviewEvaluationStatus = myInterviewIds?.let { MyEvaluationStatus.of(dto.id in it) },
                interviewQuestionnaireReady = dto.id in questionnaireReadyIds,
            )
        }
    }

    /** 개인 질문이 저장되어 있고 지원자 파트+학기의 팀 공통(PART) 질문도 있으면 질문지가 준비된 것으로 본다. */
    private fun findQuestionnaireReadyIds(applicants: List<Applicant>): Set<Long> {
        val withPersonalIds = assignedQuestionRepository
            .findApplicantIdsWithPersonalQuestion(applicants.mapNotNull { it.id })

        return applicants
            .filter { it.id in withPersonalIds }
            .groupBy { it.part.id!! to it.applicationSemester.id!! }
            .filterKeys { (partId, semesterId) ->
                questionRepository.findAllByPartIdAndSemesterId(partId, semesterId)
                    .any { it.category == QuestionCategory.PART }
            }
            .values
            .flatten()
            .mapNotNull { it.id }
            .toSet()
    }

    private fun averageSubmittedDocumentScore(evaluations: List<DocumentEvaluation>): Double? {
        val submittedScores = evaluations.filter { it.isSubmitted() }.map { it.totalScore() }

        return if (submittedScores.isEmpty()) null else submittedScores.average()
    }

    private fun averageSubmittedInterviewScore(evaluations: List<FinalEvaluation>): Double? {
        val submittedScores = evaluations.filter { it.isSubmitted() }.map { it.score }

        return if (submittedScores.isEmpty()) null else submittedScores.average()
    }

    fun updateById(command: UpdateApplicantCommand) {
        val target: Applicant = applicantReader.readById(command.targetApplicantId)
        pastSemesterPolicy.validateEditable(target.applicationSemester)

        // 과거 학기로 옮긴 지원자는 다시 수정할 수 없으므로 옮기는 것도 막는다.
        val newSemester = command.applicationSemesterId?.let { semesterReader.readById(it) } ?: target.applicationSemester
        pastSemesterPolicy.validateEditable(newSemester)

        val newState = command.state ?: target.state
        val newPart = command.partId?.let { partReader.readById(it) } ?: target.part

        if (newState == ApplicantState.ASSIGNMENT_ACCEPTED || newState == ApplicantState.ASSIGNMENT_REJECTED) {
            assignmentEvaluationValidator.validate(newPart)
        }

        val updated = Applicant(
            id = target.id,
            name = command.name ?: target.name,
            email = command.email ?: target.email,
            phoneNumber = command.phoneNumber ?: target.phoneNumber,
            age = command.age ?: target.age,
            department = command.departmentId?.let { departmentReader.readById(it).name } ?: target.department,
            studentId = command.studentId ?: target.studentId,
            part = newPart,
            state = newState,
            applicationDateTime = command.applicationDate?.atStartOfDay()?.toInstant(ZoneOffset.UTC) ?: target.applicationDateTime,
            applicationSemester = newSemester,
            academicSemester = command.academicSemester ?: target.academicSemester,
            availableTimes = command.availableTimes ?: target.availableTimes,
            interviewCompletedAt = target.interviewCompletedAt,
        )

        applicantWriter.write(updated)
    }

    fun deleteById(applicantId: Long) {
        val target: Applicant = applicantReader.readById(applicantId)
        pastSemesterPolicy.validateEditable(target.applicationSemester)

        applicantWriter.delete(target)
    }

    fun readAllStates(): List<String> {
        return ApplicantState.entries.map { it.name }
    }
}
