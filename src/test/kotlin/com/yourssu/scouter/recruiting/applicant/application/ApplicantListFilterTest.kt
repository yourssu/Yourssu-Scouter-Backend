package com.yourssu.scouter.recruiting.applicant.application

import com.yourssu.scouter.auth.support.resolver.AuthUserInfo
import com.yourssu.scouter.masterdata.division.storage.DivisionEntity
import com.yourssu.scouter.masterdata.part.storage.PartEntity
import com.yourssu.scouter.masterdata.semester.implement.Semester
import com.yourssu.scouter.masterdata.semester.storage.SemesterEntity
import com.yourssu.scouter.masterdata.support.exception.PartNotFoundException
import com.yourssu.scouter.masterdata.support.exception.SemesterNotFoundException
import com.yourssu.scouter.member.core.business.MemberPrivacyService
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantState
import com.yourssu.scouter.recruiting.applicant.storage.ApplicantEntity
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Suppress("NonAsciiCharacters")
class ApplicantListFilterTest @Autowired constructor(
    private val em: EntityManager,
    private val controller: ApplicantController,
) {

    @MockitoBean
    private lateinit var memberPrivacyService: MemberPrivacyService

    private val adminId = 1L
    private val memberId = 2L
    private val outsiderId = 3L

    private lateinit var myPart: PartEntity
    private lateinit var otherPart: PartEntity
    private lateinit var past: SemesterEntity
    private lateinit var current: SemesterEntity
    private lateinit var next: SemesterEntity

    @BeforeEach
    fun setUp() {
        val division = persist(DivisionEntity(null, "검증디비전", 99))
        myPart = persist(PartEntity(null, division, "내파트", 1))
        otherPart = persist(PartEntity(null, division, "다른파트", 2))
        val currentSemester = Semester.of(LocalDate.now())
        past = persist(SemesterEntity.from(currentSemester.previous()))
        current = persist(SemesterEntity.from(currentSemester))
        next = persist(SemesterEntity.from(currentSemester.next()))

        persist(applicant("Kim_A", myPart, current, day = 3))
        persist(applicant("kimB", myPart, current, day = 1, state = ApplicantState.FINAL_ACCEPTED))
        persist(applicant("과거", myPart, past, day = 2))
        persist(applicant("다음", myPart, next, day = 4))
        persist(applicant("타파트", otherPart, current, day = 1))
        em.flush()
        em.clear()

        whenever(memberPrivacyService.isPrivilegedUser(adminId)).thenReturn(true)
        whenever(memberPrivacyService.getMemberPartIds(memberId)).thenReturn(setOf(myPart.id!!))
        whenever(memberPrivacyService.getMemberPartIds(outsiderId)).thenReturn(emptySet())
    }

    @Test
    fun `관리자는 모든 파트와 학기의 지원자를 파트, 지원 시각 순서로 본다`() {
        assertThat(names(adminId)).containsExactly("kimB", "과거", "Kim_A", "다음", "타파트")
    }

    @Test
    fun `멤버는 자기 파트의 현재 학기와 다음 학기 지원자만 본다`() {
        assertThat(names(memberId)).containsExactly("kimB", "Kim_A", "다음")
    }

    @Test
    fun `파트가 없는 사용자는 아무 지원자도 보지 못한다`() {
        assertThat(names(outsiderId)).isEmpty()
        assertThat(names(outsiderId, partId = myPart.id)).isEmpty()
    }

    @Test
    fun `멤버가 필터로 다른 파트나 과거 학기를 지정해도 볼 수 없다`() {
        assertThat(names(memberId, partId = otherPart.id)).isEmpty()
        assertThat(names(memberId, semesterId = past.id)).isEmpty()
    }

    @Test
    fun `이름은 대소문자 구분 없이 일부만 일치해도 찾는다`() {
        assertThat(names(adminId, name = "KIM")).containsExactly("kimB", "Kim_A")
    }

    @Test
    fun `이름의 와일드카드 문자는 글자 그대로 찾는다`() {
        assertThat(names(adminId, name = "_")).containsExactly("Kim_A")
        assertThat(names(adminId, name = "%")).isEmpty()
        assertThat(names(adminId, name = "\\")).isEmpty()
    }

    @Test
    fun `상태, 학기, 파트 필터는 모두 만족하는 지원자만 남긴다`() {
        assertThat(names(adminId, states = listOf("FINAL_ACCEPTED"))).containsExactly("kimB")
        assertThat(names(adminId, semesterId = past.id)).containsExactly("과거")
        assertThat(names(adminId, partId = otherPart.id)).containsExactly("타파트")
        assertThat(names(adminId, states = listOf("UNDER_REVIEW"), semesterId = current.id, partId = myPart.id))
            .containsExactly("Kim_A")
        assertThat(names(memberId, states = listOf("UNDER_REVIEW"), semesterId = current.id, partId = myPart.id))
            .containsExactly("Kim_A")
    }

    @Test
    fun `빈 이름과 빈 상태 목록은 필터로 쓰지 않는다`() {
        assertThat(names(adminId, name = "", states = emptyList())).hasSize(5)
    }

    @Test
    fun `학기 내림차순 정렬을 유지한다`() {
        assertThat(names(adminId, sort = "SEMESTER_DESC")).containsExactly("다음", "Kim_A", "kimB", "타파트", "과거")
    }

    @Test
    fun `없는 학기나 파트는 볼 수 있는 지원자가 없어도 찾을 수 없다고 응답한다`() {
        listOf(adminId, memberId, outsiderId).forEach { userId ->
            assertThatThrownBy { names(userId, semesterId = -1L) }.isInstanceOf(SemesterNotFoundException::class.java)
            assertThatThrownBy { names(userId, partId = -1L) }.isInstanceOf(PartNotFoundException::class.java)
        }
    }

    private fun names(
        userId: Long,
        name: String? = null,
        states: List<String>? = null,
        semesterId: Long? = null,
        partId: Long? = null,
        sort: String = "DEFAULT",
    ): List<String> =
        controller.readAll(AuthUserInfo(userId), name, states, semesterId, partId, sort).body!!.map { it.name }

    private fun applicant(
        name: String,
        part: PartEntity,
        semester: SemesterEntity,
        day: Int,
        state: ApplicantState = ApplicantState.UNDER_REVIEW,
    ) = ApplicantEntity(
        name = name,
        email = "$day@example.com",
        phoneNumber = "010-0000-0000",
        age = "20",
        department = "학과",
        studentId = "20200000",
        part = part,
        state = state,
        applicationDateTime = Instant.parse("2026-01-0${day}T00:00:00Z"),
        applicationSemester = semester,
        academicSemester = "1학기",
    )

    private fun <T : Any> persist(entity: T): T = entity.also(em::persist)
}
