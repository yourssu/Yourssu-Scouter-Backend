package com.yourssu.scouter.recruiting.applicant.implement

import com.yourssu.scouter.recruiting.applicant.implement.fixture.ApplicantFixtureBuilder
import com.yourssu.scouter.recruiting.support.implement.exception.InterviewCompletionNotAllowedException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

@Suppress("NonAsciiCharacters")
class ApplicantInterviewCompletionTest {

    private val completedAt = Instant.parse("2026-12-01T00:00:00Z")

    @Test
    fun `면접 단계의 지원자는 면접을 종료하고 최초 종료 시각을 유지한다`() {
        val applicant = ApplicantFixtureBuilder().state(ApplicantState.DOCUMENT_ACCEPTED).build()

        val completed = applicant.completeInterview(completedAt)

        assertThat(completed.interviewCompletedAt).isEqualTo(completedAt)
        assertThat(completed.completeInterview(completedAt.plusSeconds(60)).interviewCompletedAt)
            .isEqualTo(completedAt)
    }

    @Test
    fun `면접 단계가 아니면 종료할 수 없다`() {
        val applicant = ApplicantFixtureBuilder().state(ApplicantState.UNDER_REVIEW).build()

        assertThatThrownBy { applicant.completeInterview(completedAt) }
            .isInstanceOf(InterviewCompletionNotAllowedException::class.java)
    }
}
