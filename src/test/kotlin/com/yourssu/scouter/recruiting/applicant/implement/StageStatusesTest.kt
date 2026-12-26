package com.yourssu.scouter.recruiting.applicant.implement

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

@Suppress("NonAsciiCharacters")
class StageStatusesTest {

    @Test
    fun `서류 평가가 제출되면 평가 대기에서 평가 중이 된다`() {
        assertThat(statuses(ApplicantState.UNDER_REVIEW).document).isEqualTo(DocumentStatus.WAITING)
        assertThat(statuses(ApplicantState.UNDER_REVIEW, documentSubmitted = true).document)
            .isEqualTo(DocumentStatus.IN_PROGRESS)
    }

    @Test
    fun `서류 합격자는 과제가 있으면 과제 탭에 속한다`() {
        val result = statuses(ApplicantState.DOCUMENT_ACCEPTED, hasAssignment = true)

        assertThat(result).isEqualTo(StageStatuses(DocumentStatus.PASSED, assignment = AssignmentStatus.PENDING))
    }

    @Test
    fun `서류 합격자는 과제가 없으면 면접 진행 전이 된다`() {
        val result = statuses(ApplicantState.DOCUMENT_ACCEPTED)

        assertThat(result).isEqualTo(StageStatuses(DocumentStatus.PASSED, interview = InterviewStatus.BEFORE))
    }

    @Test
    fun `면접 종료 후에는 제출 여부에 따라 평가 대기와 평가 중으로 나뉜다`() {
        assertThat(statuses(ApplicantState.DOCUMENT_ACCEPTED, completed = true).interview)
            .isEqualTo(InterviewStatus.WAITING)
        assertThat(statuses(ApplicantState.DOCUMENT_ACCEPTED, completed = true, interviewSubmitted = true).interview)
            .isEqualTo(InterviewStatus.IN_PROGRESS)
    }

    @Test
    fun `최종 합격자는 인큐베이팅 탭에 속한다`() {
        val result = statuses(ApplicantState.FINAL_ACCEPTED)

        assertThat(result.interview).isEqualTo(InterviewStatus.PASSED)
        assertThat(result.incubating).isEqualTo(IncubatingStatus.IN_PROGRESS)
        assertThat(result.assignment).isNull()
    }

    private fun statuses(
        state: ApplicantState,
        hasAssignment: Boolean = false,
        isInInterviewStage: Boolean = state == ApplicantState.ASSIGNMENT_ACCEPTED ||
            (state == ApplicantState.DOCUMENT_ACCEPTED && !hasAssignment),
        documentSubmitted: Boolean = false,
        completed: Boolean = false,
        interviewSubmitted: Boolean = false,
    ) = StageStatuses.of(state, hasAssignment, isInInterviewStage, documentSubmitted, completed, interviewSubmitted)
}
