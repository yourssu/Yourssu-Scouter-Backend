package com.yourssu.scouter.recruiting.applicant.business

import com.yourssu.scouter.masterdata.part.implement.fixture.PartFixtureBuilder
import com.yourssu.scouter.masterdata.semester.implement.fixture.SemesterFixtureBuilder
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantRepository
import com.yourssu.scouter.recruiting.applicant.implement.fixture.ApplicantFixtureBuilder
import com.yourssu.scouter.recruiting.interviewQuestion.implement.AssignedQuestionRepository
import com.yourssu.scouter.recruiting.interviewQuestion.implement.Question
import com.yourssu.scouter.recruiting.interviewQuestion.implement.QuestionCategory
import com.yourssu.scouter.recruiting.interviewQuestion.implement.QuestionRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@Suppress("NonAsciiCharacters")
class ApplicantServiceQuestionnaireReadyTest {

    private val applicantRepository: ApplicantRepository = mock()
    private val assignedQuestionRepository: AssignedQuestionRepository = mock()
    private val questionRepository: QuestionRepository = mock()

    private val service = ApplicantService(
        applicantWriter = mock(),
        applicantReader = mock(),
        applicantRepository = applicantRepository,
        applicantAnswerReader = mock(),
        departmentReader = mock(),
        partReader = mock(),
        semesterReader = mock(),
        documentEvaluationReader = mock(),
        finalEvaluationReader = mock(),
        assignmentEvaluationValidator = mock(),
        documentEvaluationRepository = mock(),
        finalEvaluationRepository = mock(),
        assignedQuestionRepository = assignedQuestionRepository,
        questionRepository = questionRepository,
        pastSemesterPolicy = mock(),
    )

    @Test
    fun `개인 질문과 파트 질문이 모두 있는 지원자만 질문지가 준비된 상태다`() {
        val semester = SemesterFixtureBuilder().id(1L).build()
        val partWithQuestion = PartFixtureBuilder().id(10L).division(divisionWithId()).build()
        val partWithoutQuestion = PartFixtureBuilder().id(20L).division(divisionWithId()).build()
        val applicants = listOf(1L to partWithQuestion, 2L to partWithQuestion, 3L to partWithoutQuestion)
            .map { (id, part) -> ApplicantFixtureBuilder().id(id).part(part).applicationSemester(semester).build() }
        val partQuestion: Question = mock()
        whenever(partQuestion.category).thenReturn(QuestionCategory.PART)
        whenever(applicantRepository.search(any())).thenReturn(applicants)
        whenever(assignedQuestionRepository.findApplicantIdsWithPersonalQuestion(listOf(1L, 2L, 3L)))
            .thenReturn(setOf(1L, 3L))
        whenever(questionRepository.findAllByPartIdAndSemesterId(10L, 1L)).thenReturn(listOf(partQuestion))

        val result = service.readAllByFilters(
            scope = ApplicantAccessScope.PRIVILEGED,
            name = null,
            states = null,
            semesterId = null,
            partId = null,
        )

        assertThat(result.filter { it.interviewQuestionnaireReady }.map { it.id }).containsExactly(1L)
    }

    private fun divisionWithId() =
        com.yourssu.scouter.masterdata.division.implement.fixture.DivisionFixtureBuilder().id(1L).build()
}
