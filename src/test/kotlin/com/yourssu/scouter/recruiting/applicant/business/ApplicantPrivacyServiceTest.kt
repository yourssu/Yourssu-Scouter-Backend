package com.yourssu.scouter.recruiting.applicant.business

import com.yourssu.scouter.recruiting.support.implement.PastSemesterPolicy

import com.yourssu.scouter.recruiting.applicant.implement.ApplicantRepository
import com.yourssu.scouter.recruiting.applicant.implement.fixture.ApplicantFixtureBuilder
import com.yourssu.scouter.recruiting.support.business.exception.ApplicantAccessDeniedException
import com.yourssu.scouter.masterdata.part.implement.fixture.PartFixtureBuilder
import com.yourssu.scouter.masterdata.semester.implement.Semester
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.LocalDate

@Suppress("NonAsciiCharacters")
class ApplicantPrivacyServiceTest {

    private val applicantRepository: ApplicantRepository = mock()
    private val service = ApplicantPrivacyService(applicantRepository = applicantRepository, pastSemesterPolicy = PastSemesterPolicy())

    @Nested
    @DisplayName("validateAccessible 호출 시")
    inner class ValidateAccessibleTest {

        private val memberScope = ApplicantAccessScope(isPrivileged = false, memberPartIds = setOf(10L))

        @Test
        fun `같은 파트의 현재 학기 지원자는 통과한다`() {
            givenApplicant(partId = 10L, semester = currentSemester)

            assertThatCode { service.validateAccessible(memberScope, 1L) }.doesNotThrowAnyException()
        }

        @Test
        fun `다른 파트의 지원자는 거절한다`() {
            givenApplicant(partId = 20L, semester = currentSemester)

            assertThatThrownBy { service.validateAccessible(memberScope, 1L) }
                .isInstanceOf(ApplicantAccessDeniedException::class.java)
        }

        @Test
        fun `같은 파트여도 과거 학기 지원자는 거절한다`() {
            givenApplicant(partId = 10L, semester = currentSemester.previous())

            assertThatThrownBy { service.validateAccessible(memberScope, 1L) }
                .isInstanceOf(ApplicantAccessDeniedException::class.java)
        }

        @Test
        fun `privileged 유저는 파트와 학기에 관계없이 통과한다`() {
            givenApplicant(partId = 20L, semester = currentSemester.previous())

            assertThatCode { service.validateAccessible(ApplicantAccessScope(true, emptySet()), 1L) }
                .doesNotThrowAnyException()
        }

        @Test
        fun `거절 메시지를 지정할 수 있다`() {
            givenApplicant(partId = 20L, semester = currentSemester)

            assertThatThrownBy { service.validateAccessible(memberScope, 1L, "수정할 권한이 없습니다.") }
                .hasMessage("수정할 권한이 없습니다.")
        }

        private fun givenApplicant(partId: Long, semester: Semester) {
            val applicant = ApplicantFixtureBuilder()
                .id(1L)
                .part(PartFixtureBuilder().id(partId).build())
                .applicationSemester(semester)
                .build()
            whenever(applicantRepository.findById(1L)).thenReturn(applicant)
        }
    }

    private val currentSemester = Semester.of(LocalDate.now())
}
