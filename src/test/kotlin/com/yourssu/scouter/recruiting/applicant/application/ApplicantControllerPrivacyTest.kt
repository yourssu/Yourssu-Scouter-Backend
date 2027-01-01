package com.yourssu.scouter.recruiting.applicant.application

import com.yourssu.scouter.recruiting.applicant.business.dto.ApplicantDto
import com.yourssu.scouter.recruiting.applicant.business.ApplicantPrivacyService
import com.yourssu.scouter.recruiting.applicant.business.ApplicantService
import com.yourssu.scouter.recruiting.support.business.exception.ApplicantAccessDeniedException
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantState
import com.yourssu.scouter.auth.support.resolver.AuthUserInfo
import com.yourssu.scouter.masterdata.division.business.dto.DivisionDto
import com.yourssu.scouter.masterdata.part.business.dto.PartDto
import com.yourssu.scouter.masterdata.semester.business.dto.SemesterDto
import com.yourssu.scouter.masterdata.semester.implement.Term
import com.yourssu.scouter.member.core.business.MemberPrivacyService
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.time.Instant
import java.time.Year

@Suppress("NonAsciiCharacters")
class ApplicantControllerPrivacyTest {

    private val applicantService: ApplicantService = mock()
    private val applicantPrivacyService: ApplicantPrivacyService = mock()
    private val memberPrivacyService: MemberPrivacyService = mock()

    private val controller = ApplicantController(
        applicantService = applicantService,
        applicantPrivacyService = applicantPrivacyService,
        memberPrivacyService = memberPrivacyService,
    )

    @Nested
    @DisplayName("readById 호출 시")
    inner class ReadByIdTest {

        @Test
        fun `권한 있으면 전체 정보가 반환된다`() {
            // given
            val authUserInfo = AuthUserInfo(userId = 1L)
            val dto = createApplicantDto(partId = 10L)
            whenever(applicantService.readById(1L, 1L)).thenReturn(dto)

            // when
            val responseEntity = controller.readById(
                authUserInfo = authUserInfo,
                applicantId = 1L,
            )
            val body = responseEntity.body!!

            // then
            assertThat(body.email).isEqualTo(dto.email)
            assertThat(body.phoneNumber).isEqualTo(dto.phoneNumber)
            assertThat(body.studentId).isEqualTo(dto.studentId)
        }

        @Test
        fun `권한 없으면 ApplicantAccessDeniedException이 발생한다`() {
            // given
            val authUserInfo = AuthUserInfo(userId = 1L)
            whenever(applicantPrivacyService.validateAccessible(any(), eq(1L), any()))
                .thenThrow(ApplicantAccessDeniedException("해당 지원자의 정보를 조회할 권한이 없습니다."))

            // when & then
            assertThatThrownBy {
                controller.readById(
                    authUserInfo = authUserInfo,
                    applicantId = 1L,
                )
            }.isInstanceOf(ApplicantAccessDeniedException::class.java)
            verifyNoInteractions(applicantService)
        }
    }

    private fun createApplicantDto(partId: Long, name: String = "홍길동"): ApplicantDto {
        val divisionDto = DivisionDto(id = 1L, name = "개발")
        val partDto = PartDto(id = partId, division = divisionDto, name = "Server")
        val semesterDto = SemesterDto(id = 1L, year = Year.of(2025), term = Term.SPRING)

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
