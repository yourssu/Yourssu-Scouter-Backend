package com.yourssu.scouter.recruiting.applicant.business

import com.yourssu.scouter.recruiting.support.implement.PastSemesterPolicy
import com.yourssu.scouter.recruiting.applicant.business.dto.ApplicantDto

import com.yourssu.scouter.recruiting.applicant.implement.ApplicantState
import com.yourssu.scouter.masterdata.division.business.dto.DivisionDto
import com.yourssu.scouter.masterdata.part.business.dto.PartDto
import com.yourssu.scouter.masterdata.semester.business.dto.SemesterDto
import com.yourssu.scouter.masterdata.semester.implement.Semester
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import java.time.Instant
import java.time.LocalDate

@Suppress("NonAsciiCharacters")
class ApplicantPrivacyServiceTest {

    private val service = ApplicantPrivacyService(applicantReader = mock(), pastSemesterPolicy = PastSemesterPolicy())

    @Nested
    @DisplayName("filterAccessibleApplicants 호출 시")
    inner class FilterAccessibleApplicantsTest {

        @Test
        fun `privileged 유저이면 모든 지원자가 반환된다`() {
            // given
            val dtos = listOf(
                createApplicantDto(partId = 10L),
                createApplicantDto(partId = 20L),
            )
            val scope = ApplicantAccessScope(isPrivileged = true, memberPartIds = emptySet())

            // when
            val result = service.filterAccessibleApplicants(scope, dtos)

            // then
            assertThat(result).hasSize(2)
        }

        @Test
        fun `privileged가 아니면 같은 파트의 지원자만 반환된다`() {
            // given
            val dtos = listOf(
                createApplicantDto(partId = 10L, name = "같은파트"),
                createApplicantDto(partId = 20L, name = "다른파트"),
            )
            val scope = ApplicantAccessScope(isPrivileged = false, memberPartIds = setOf(10L))

            // when
            val result = service.filterAccessibleApplicants(scope, dtos)

            // then
            assertThat(result).hasSize(1)
            assertThat(result.first().name).isEqualTo("같은파트")
        }

        @Test
        fun `과거 학기 지원자는 privileged 유저에게만 반환된다`() {
            // given
            val dtos = listOf(
                createApplicantDto(partId = 10L, name = "과거", semester = currentSemester.previous()),
                createApplicantDto(partId = 10L, name = "현재"),
                createApplicantDto(partId = 10L, name = "다음", semester = currentSemester.next()),
            )

            // when
            val memberResult = service.filterAccessibleApplicants(ApplicantAccessScope(false, setOf(10L)), dtos)
            val adminResult = service.filterAccessibleApplicants(ApplicantAccessScope(true, emptySet()), dtos)

            // then
            assertThat(memberResult.map { it.name }).containsExactly("현재", "다음")
            assertThat(adminResult.map { it.name }).containsExactly("과거", "현재", "다음")
        }

        @Test
        fun `멤버가 아닌 유저는 빈 목록이 반환된다`() {
            // given
            val dtos = listOf(createApplicantDto(partId = 10L))
            val scope = ApplicantAccessScope(isPrivileged = false, memberPartIds = emptySet())

            // when
            val result = service.filterAccessibleApplicants(scope, dtos)

            // then
            assertThat(result).isEmpty()
        }

        @Test
        fun `빈 목록이 입력되면 빈 목록이 반환된다`() {
            // given
            val scope = ApplicantAccessScope(isPrivileged = false, memberPartIds = setOf(10L))

            // when
            val result = service.filterAccessibleApplicants(scope, emptyList())

            // then
            assertThat(result).isEmpty()
        }
    }

    private val currentSemester = Semester.of(LocalDate.now())

    private fun createApplicantDto(
        partId: Long,
        name: String = "홍길동",
        semester: Semester = currentSemester,
    ): ApplicantDto {
        val divisionDto = DivisionDto(id = 1L, name = "개발")
        val partDto = PartDto(id = partId, division = divisionDto, name = "Server")
        val semesterDto = SemesterDto(id = 1L, year = semester.year, term = semester.term)

        return ApplicantDto(
            id = 1L,
            name = name,
            email = "test@example.com",
            phoneNumber = "010-1234-5678",
            age = "24",
            department = "컴퓨터공학과",
            studentId = "20201234",
            part = partDto,
            state = ApplicantState.UNDER_REVIEW,
            applicationDateTime = Instant.parse("2025-03-01T00:00:00Z"),
            applicationSemester = semesterDto,
            academicSemester = "4학기",
            availableTimes = listOf(Instant.parse("2025-03-10T09:00:00Z")),
        )
    }
}
