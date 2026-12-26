package com.yourssu.scouter.recruiting.applicant.implement

/** 지원자 목록의 탭별 상태. 값이 null 이면 해당 탭에 속하지 않는 지원자다. */
data class StageStatuses(
    val document: DocumentStatus,
    val assignment: AssignmentStatus? = null,
    val interview: InterviewStatus? = null,
    val incubating: IncubatingStatus? = null,
) {

    companion object {
        fun of(
            state: ApplicantState,
            hasAssignment: Boolean,
            isInInterviewStage: Boolean,
            hasSubmittedDocumentEvaluation: Boolean,
            interviewCompleted: Boolean,
            hasSubmittedInterviewEvaluation: Boolean,
        ): StageStatuses {
            val ongoingInterview = when {
                !interviewCompleted -> InterviewStatus.BEFORE
                hasSubmittedInterviewEvaluation -> InterviewStatus.IN_PROGRESS
                else -> InterviewStatus.WAITING
            }
            val passedAssignment = if (hasAssignment) AssignmentStatus.PASSED else null

            return when (state) {
                ApplicantState.UNDER_REVIEW -> StageStatuses(
                    document = if (hasSubmittedDocumentEvaluation) DocumentStatus.IN_PROGRESS else DocumentStatus.WAITING,
                )

                ApplicantState.DOCUMENT_REJECTED -> StageStatuses(document = DocumentStatus.FAILED)

                ApplicantState.DOCUMENT_ACCEPTED -> StageStatuses(
                    document = DocumentStatus.PASSED,
                    assignment = if (hasAssignment) AssignmentStatus.PENDING else null,
                    interview = if (isInInterviewStage) ongoingInterview else null,
                )

                ApplicantState.ASSIGNMENT_REJECTED -> StageStatuses(
                    document = DocumentStatus.PASSED,
                    assignment = AssignmentStatus.FAILED,
                )

                ApplicantState.ASSIGNMENT_ACCEPTED -> StageStatuses(
                    document = DocumentStatus.PASSED,
                    assignment = AssignmentStatus.PASSED,
                    interview = if (isInInterviewStage) ongoingInterview else null,
                )

                ApplicantState.INTERVIEW_REJECTED -> StageStatuses(
                    document = DocumentStatus.PASSED,
                    assignment = passedAssignment,
                    interview = InterviewStatus.FAILED,
                )

                ApplicantState.FINAL_ACCEPTED -> StageStatuses(
                    document = DocumentStatus.PASSED,
                    assignment = passedAssignment,
                    interview = InterviewStatus.PASSED,
                    incubating = IncubatingStatus.IN_PROGRESS,
                )

                ApplicantState.INCUBATING_REJECTED -> StageStatuses(
                    document = DocumentStatus.PASSED,
                    assignment = passedAssignment,
                    interview = InterviewStatus.PASSED,
                    incubating = IncubatingStatus.FAILED,
                )
            }
        }
    }
}
