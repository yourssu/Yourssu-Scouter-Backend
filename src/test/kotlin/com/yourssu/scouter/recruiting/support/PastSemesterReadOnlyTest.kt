package com.yourssu.scouter.recruiting.support

import com.yourssu.scouter.masterdata.division.storage.DivisionEntity
import com.yourssu.scouter.masterdata.part.storage.PartEntity
import com.yourssu.scouter.masterdata.semester.implement.Semester
import com.yourssu.scouter.masterdata.semester.storage.SemesterEntity
import com.yourssu.scouter.recruiting.applicant.business.AdminApplicantService
import com.yourssu.scouter.recruiting.applicant.business.ApplicantPrivacyService
import com.yourssu.scouter.recruiting.applicant.business.ApplicantService
import com.yourssu.scouter.recruiting.applicant.business.dto.UpdateApplicantCommand
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantState
import com.yourssu.scouter.recruiting.applicant.storage.ApplicantAnswerEntity
import com.yourssu.scouter.recruiting.applicant.storage.ApplicantEntity
import com.yourssu.scouter.recruiting.comment.business.CommentService
import com.yourssu.scouter.recruiting.comment.business.dto.CreateDocumentCommentCommand
import com.yourssu.scouter.recruiting.comment.business.dto.UpdateDocumentCommentCommand
import com.yourssu.scouter.recruiting.comment.implement.CommentCategory
import com.yourssu.scouter.recruiting.comment.storage.DocumentCommentEntity
import com.yourssu.scouter.recruiting.evaluation.business.DocumentEvaluationService
import com.yourssu.scouter.recruiting.evaluation.business.InterviewEvaluationService
import com.yourssu.scouter.recruiting.evaluation.business.dto.SaveDocumentEvaluationCommand
import com.yourssu.scouter.recruiting.evaluation.business.dto.SaveInterviewEvaluationCommand
import com.yourssu.scouter.recruiting.evaluation.implement.DocumentResult
import com.yourssu.scouter.recruiting.evaluation.implement.InterviewResult
import com.yourssu.scouter.recruiting.interviewQuestion.application.dto.CreateQuestionsRequest
import com.yourssu.scouter.recruiting.interviewQuestion.application.dto.UpdatePartQuestionsRequest
import com.yourssu.scouter.recruiting.interviewQuestion.business.AssignedQuestionService
import com.yourssu.scouter.recruiting.interviewQuestion.business.QuestionService
import com.yourssu.scouter.recruiting.interviewQuestion.business.dto.SaveAssignedQuestionsCommand
import com.yourssu.scouter.recruiting.schedule.business.ScheduleService
import com.yourssu.scouter.recruiting.schedule.business.dto.CreateScheduleCommand
import com.yourssu.scouter.recruiting.schedule.business.dto.UpdateScheduleLocationCommand
import com.yourssu.scouter.recruiting.schedule.implement.ScheduleLocationType
import com.yourssu.scouter.recruiting.schedule.storage.ScheduleEntity
import com.yourssu.scouter.recruiting.support.business.exception.ApplicantAccessDeniedException
import com.yourssu.scouter.recruiting.support.implement.exception.PastSemesterReadOnlyException
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Suppress("NonAsciiCharacters")
class PastSemesterReadOnlyTest @Autowired constructor(
    private val em: EntityManager,
    private val applicantService: ApplicantService,
    private val adminApplicantService: AdminApplicantService,
    private val applicantPrivacyService: ApplicantPrivacyService,
    private val documentEvaluationService: DocumentEvaluationService,
    private val interviewEvaluationService: InterviewEvaluationService,
    private val commentService: CommentService,
    private val assignedQuestionService: AssignedQuestionService,
    private val questionService: QuestionService,
    private val scheduleService: ScheduleService,
) {

    private val authorUserId = 1L
    private val startTime = Instant.parse("2026-10-05T01:00:00Z")
    private val currentSemester = Semester.of(LocalDate.now())
    private val pastSemester = currentSemester.previous()

    private lateinit var part: PartEntity
    private lateinit var past: ApplicantEntity
    private lateinit var current: ApplicantEntity
    private lateinit var pastSchedule: ScheduleEntity
    private lateinit var currentSchedule: ScheduleEntity

    @BeforeEach
    fun setUp() {
        val division = persist(DivisionEntity(null, "검증디비전", 99))
        part = persist(PartEntity(null, division, "검증파트", 99))
        past = persist(applicant("과거지원자", pastSemester))
        current = persist(applicant("현재지원자", currentSemester))
        pastSchedule = persist(schedule(past))
        currentSchedule = persist(schedule(current))
        em.flush()
    }

    @TestFactory
    fun `과거 학기 지원자를 바꾸는 요청은 모두 거절한다`(): List<DynamicTest> {
        val pastId = past.id!!
        val comment = persist(comment(CommentCategory.DOCUMENT))
        val interviewComment = persist(comment(CommentCategory.INTERVIEW))
        val answer = persist(ApplicantAnswerEntity(null, past, "질문", "답변", null))
        em.flush()
        val newComment = CreateDocumentCommentCommand(pastId, 1L, authorUserId, "내용")
        val semester = "${pastSemester.year}-${pastSemester.term.intValue}"

        return listOf<Pair<String, () -> Unit>>(
            "지원자 상태 수정" to { applicantService.updateById(UpdateApplicantCommand(pastId, state = ApplicantState.FINAL_ACCEPTED)) },
            "지원자를 현재 학기로 이동" to {
                applicantService.updateById(UpdateApplicantCommand(pastId, applicationSemesterId = current.applicationSemester.id))
            },
            "현재 지원자를 과거 학기로 이동" to {
                applicantService.updateById(UpdateApplicantCommand(current.id!!, applicationSemesterId = past.applicationSemester.id))
            },
            "지원자 삭제" to { applicantService.deleteById(pastId) },
            "면접 종료" to { applicantService.completeInterview(pastId) },
            "답변 추가" to { adminApplicantService.addAnswer(pastId, "질문", "답변", null) },
            "답변 수정" to { adminApplicantService.updateAnswer(answer.id!!, "질문", "새 답변", null) },
            "답변 삭제" to { adminApplicantService.deleteAnswer(answer.id!!) },
            "서류 평가 저장" to {
                documentEvaluationService.save(
                    SaveDocumentEvaluationCommand(pastId, authorUserId, emptyList(), "", DocumentResult.PENDING, submit = true),
                )
            },
            "서류 평가 삭제" to { documentEvaluationService.deleteByEvaluator(pastId, authorUserId) },
            "면접 평가 저장" to {
                interviewEvaluationService.save(
                    SaveInterviewEvaluationCommand(pastId, authorUserId, emptyList(), "", InterviewResult.PENDING),
                )
            },
            "면접 평가 삭제" to { interviewEvaluationService.deleteByEvaluator(pastId, authorUserId) },
            "서류 코멘트 작성" to { commentService.createDocumentComment(newComment) },
            "면접 코멘트 작성" to { commentService.createInterviewComment(newComment) },
            "서류 코멘트 수정" to {
                commentService.updateDocumentComment(UpdateDocumentCommentCommand(comment.id!!, authorUserId, "수정"))
            },
            "서류 코멘트 삭제" to { commentService.deleteDocumentCommentById(comment.id!!, authorUserId) },
            "면접 코멘트 삭제" to { commentService.deleteInterviewCommentById(interviewComment.id!!, authorUserId) },
            "질문지 저장" to { assignedQuestionService.upsert(pastId, SaveAssignedQuestionsCommand(emptyList())) },
            "공통 질문 저장" to { questionService.upsert(semester, CreateQuestionsRequest()) },
            "파트 질문 저장" to { questionService.upsertParts(part.id!!, semester, UpdatePartQuestionsRequest(emptyList())) },
            "면접 일정 생성" to { scheduleService.createSchedules(listOf(scheduleCommand(past))) },
            "면접 장소 변경" to {
                scheduleService.updateLocation(UpdateScheduleLocationCommand(pastSchedule.id!!, ScheduleLocationType.ONLINE, null))
            },
        ).map { (name, request) ->
            DynamicTest.dynamicTest(name) {
                assertThatThrownBy { request() }.isInstanceOf(PastSemesterReadOnlyException::class.java)
            }
        }
    }

    @Test
    fun `현재 학기 지원자는 그대로 수정할 수 있다`() {
        applicantService.updateById(UpdateApplicantCommand(current.id!!, state = ApplicantState.DOCUMENT_ACCEPTED))

        assertThat(applicantService.readById(current.id!!).state).isEqualTo(ApplicantState.DOCUMENT_ACCEPTED)
    }

    @Test
    fun `과거 학기 지원자의 세부 정보는 관리자만 읽을 수 있다`() {
        assertThatThrownBy { applicantPrivacyService.validateSemesterReadable(past.id!!, isPrivileged = false) }
            .isInstanceOf(ApplicantAccessDeniedException::class.java)
        assertThatCode {
            applicantPrivacyService.validateSemesterReadable(past.id!!, isPrivileged = true)
            applicantPrivacyService.validateSemesterReadable(current.id!!, isPrivileged = false)
        }.doesNotThrowAnyException()
    }

    @Test
    fun `과거 학기 일정은 관리자 조회에만 포함된다`() {
        assertThat(scheduleNames(includePastSemesters = false)).containsExactly("현재지원자")
        assertThat(scheduleNames(includePastSemesters = true)).containsExactlyInAnyOrder("과거지원자", "현재지원자")
    }

    @Test
    fun `파트 일정을 교체할 때 요청에 없는 과거 학기 일정은 남고 현재 학기 일정은 지워진다`() {
        scheduleService.updateByPart(part.id!!, emptyList())
        em.flush()

        assertThat(scheduleNames(includePastSemesters = true)).containsExactly("과거지원자")
    }

    @Test
    fun `이미 있는 과거 학기 일정을 그대로 담은 교체 요청은 성공한다`() {
        scheduleService.updateByPart(part.id!!, listOf(scheduleCommand(past), scheduleCommand(current)))
        em.flush()

        assertThat(scheduleNames(includePastSemesters = true)).containsExactlyInAnyOrder("과거지원자", "현재지원자")
    }

    @Test
    fun `파트 일정을 모두 삭제해도 과거 학기 일정은 남는다`() {
        val deleted = scheduleService.deleteByPart(part.id!!)
        em.flush()

        assertThat(deleted).isEqualTo(1)
        assertThat(scheduleNames(includePastSemesters = true)).containsExactly("과거지원자")
    }

    @Test
    fun `어드민 화면에서는 개인정보 파기를 위해 과거 학기 지원자를 삭제할 수 있다`() {
        val pastId = past.id!!

        adminApplicantService.deleteWithRelatedData(pastId)
        em.flush()
        em.clear()

        assertThat(em.find(ApplicantEntity::class.java, pastId)).isNull()
    }

    private fun scheduleNames(includePastSemesters: Boolean): List<String> =
        scheduleService.readSchedules(part.id!!, includePastSemesters).map { it.name }

    private fun scheduleCommand(applicant: ApplicantEntity) =
        CreateScheduleCommand(applicant.id!!, startTime, startTime.plusSeconds(1800), part.id!!, ScheduleLocationType.CLUB_ROOM)

    private fun schedule(applicant: ApplicantEntity) = ScheduleEntity(
        part = part,
        applicant = applicant,
        startTime = startTime,
        endTime = startTime.plusSeconds(1800),
        locationType = ScheduleLocationType.CLUB_ROOM,
    )

    private fun comment(category: CommentCategory) = DocumentCommentEntity(
        id = null,
        applicantId = past.id!!,
        sectionId = 1L,
        authorUserId = authorUserId,
        content = "코멘트",
        parentCommentId = null,
        category = category,
    )

    private fun applicant(name: String, semester: Semester) = ApplicantEntity(
        id = null,
        name = name,
        email = "$name@example.com",
        phoneNumber = "010-0000-0000",
        age = "23",
        department = "컴퓨터학부",
        studentId = "202601001",
        part = part,
        state = ApplicantState.UNDER_REVIEW,
        applicationDateTime = Instant.parse("2026-09-01T00:00:00Z"),
        applicationSemester = semesterEntity(semester),
        academicSemester = "3-1",
    )

    private fun semesterEntity(semester: Semester): SemesterEntity =
        em.createQuery("SELECT s FROM SemesterEntity s WHERE s.year = :year AND s.term = :term", SemesterEntity::class.java)
            .setParameter("year", semester.year)
            .setParameter("term", semester.term)
            .singleResult

    private fun <T : Any> persist(entity: T): T = entity.also(em::persist)
}
