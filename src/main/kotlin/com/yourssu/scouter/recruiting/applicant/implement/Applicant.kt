package com.yourssu.scouter.recruiting.applicant.implement

import com.yourssu.scouter.masterdata.part.implement.Part
import com.yourssu.scouter.masterdata.semester.implement.Semester
import com.yourssu.scouter.recruiting.support.implement.exception.InterviewCompletionNotAllowedException
import java.time.Instant

class Applicant(
    val id: Long? = null,
    val name: String,
    val email: String,
    val phoneNumber: String,
    val age: String,
    val department: String,
    val studentId: String,
    val part: Part,
    val state: ApplicantState,
    val applicationDateTime: Instant,
    val applicationSemester: Semester,
    val academicSemester: String,
    val availableTimes: List<Instant>,
    /** 면접을 종료한 시각. null 이면 종료 전이다. 수정할 때 값이 지워지지 않도록 기본값을 두지 않는다. */
    val interviewCompletedAt: Instant?,
) : Comparable<Applicant> {

    companion object {
        val ATTRIBUTE_KEYS = setOf(
            "applicant.name", "applicant.email", "applicant.phoneNumber",
            "applicant.department", "applicant.studentId", "applicant.age",
            "applicant.academicSemester", "applicant.part.name",
        )
    }

    /** 현재 파트 설정과 지원자 상태를 기준으로 면접 진행 단계인지 판단한다. */
    fun isInInterviewStage(): Boolean =
        state == ApplicantState.ASSIGNMENT_ACCEPTED ||
            (state == ApplicantState.DOCUMENT_ACCEPTED && !part.hasAssignment)

    /** 면접 단계의 지원자만 면접을 종료할 수 있다. 이미 종료했다면 최초 종료 시각을 유지한다. */
    fun completeInterview(completedAt: Instant): Applicant {
        if (!isInInterviewStage()) {
            throw InterviewCompletionNotAllowedException("면접 단계의 지원자만 면접을 종료할 수 있습니다.")
        }

        return Applicant(
            id = id,
            name = name,
            email = email,
            phoneNumber = phoneNumber,
            age = age,
            department = department,
            studentId = studentId,
            part = part,
            state = state,
            applicationDateTime = applicationDateTime,
            applicationSemester = applicationSemester,
            academicSemester = academicSemester,
            availableTimes = availableTimes,
            interviewCompletedAt = interviewCompletedAt ?: completedAt,
        )
    }

    fun toAttributeMap(): Map<String, String> = mapOf(
        "applicant.name" to name,
        "applicant.email" to email,
        "applicant.phoneNumber" to phoneNumber,
        "applicant.department" to department,
        "applicant.studentId" to studentId,
        "applicant.age" to age,
        "applicant.academicSemester" to academicSemester,
        "applicant.part.name" to part.name,
    )

    override fun compareTo(other: Applicant): Int {
        val partCompare = this.part.compareTo(other.part)
        if (partCompare != 0) {
            return partCompare
        }

        return this.applicationDateTime.compareTo(other.applicationDateTime)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Applicant

        return id == other.id
    }

    override fun hashCode(): Int {
        return id?.hashCode() ?: 0
    }
}
