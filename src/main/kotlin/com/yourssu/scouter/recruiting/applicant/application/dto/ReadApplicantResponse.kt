package com.yourssu.scouter.recruiting.applicant.application.dto

import com.yourssu.scouter.recruiting.applicant.business.dto.ApplicantDto
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantState
import com.yourssu.scouter.recruiting.applicant.implement.AssignmentStatus
import com.yourssu.scouter.recruiting.applicant.implement.DocumentStatus
import com.yourssu.scouter.recruiting.applicant.implement.IncubatingStatus
import com.yourssu.scouter.recruiting.applicant.implement.InterviewStatus
import com.yourssu.scouter.recruiting.applicant.implement.MyEvaluationStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class ReadApplicantResponse(

    val applicantId: Long,

    val division: String,

    val part: String,

    val name: String,

    val state: ApplicantState,

    val applicationDate: LocalDate,

    val applicationSemester: String,

    val email: String,

    val phoneNumber: String,

    val department: String,

    val studentId: String,

    val academicSemester: String,

    val age: String,

    val availableTimes: List<Instant>,

    val documentAverageScore: Double?,

    val interviewAverageScore: Double?,

    val partId: Long,

    @field:Schema(description = "서류 탭 상태. WAITING(평가 대기), IN_PROGRESS(제출된 평가 1건 이상), PASSED(합격), FAILED(불합격)", types = ["string", "null"])
    val documentStatus: DocumentStatus?,

    @field:Schema(description = "과제 탭 상태. PENDING(결과 대기), PASSED(합격), FAILED(불합격). null 이면 과제 탭에 속하지 않는 지원자", types = ["string", "null"])
    val assignmentStatus: AssignmentStatus?,

    @field:Schema(description = "면접 탭 상태. BEFORE(면접 종료 전), WAITING(면접 종료 후 평가 대기), IN_PROGRESS(면접 종료 후 제출된 평가 1건 이상), PASSED(합격), FAILED(불합격). null 이면 면접 탭에 속하지 않는 지원자", types = ["string", "null"])
    val interviewStatus: InterviewStatus?,

    @field:Schema(description = "인큐베이팅 탭 상태. IN_PROGRESS(인큐베이팅 중), FAILED(탈락). null 이면 인큐베이팅 탭에 속하지 않는 지원자", types = ["string", "null"])
    val incubatingStatus: IncubatingStatus?,

    @field:Schema(description = "조회하는 사용자의 서류 평가 제출 여부. SUBMITTED(제출 완료), NOT_SUBMITTED(미완료)", types = ["string", "null"])
    val myDocumentEvaluationStatus: MyEvaluationStatus?,

    @field:Schema(description = "조회하는 사용자의 면접 평가 제출 여부. SUBMITTED(제출 완료), NOT_SUBMITTED(미완료)", types = ["string", "null"])
    val myInterviewEvaluationStatus: MyEvaluationStatus?,

    @field:Schema(description = "면접 질문지 준비 여부. 개인 질문과 팀 공통(파트) 질문이 모두 있으면 true. interviewStatus 가 BEFORE 일 때 true 면 '면접 진행', false 면 '질문지 설계' 버튼", type = "boolean")
    val interviewQuestionnaireReady: Boolean,
) {

    companion object {
        fun from(applicantDto: ApplicantDto): ReadApplicantResponse = ReadApplicantResponse(
            applicantId = applicantDto.id,
            division = applicantDto.part.division.name,
            part = applicantDto.part.name,
            name = applicantDto.name,
            state = applicantDto.state,
            applicationDate = applicantDto.applicationDateTime.atZone(ZoneOffset.UTC).toLocalDate(),
            applicationSemester = applicantDto.applicationSemester.toString(),
            email = applicantDto.email,
            phoneNumber = applicantDto.phoneNumber,
            department = applicantDto.department,
            studentId = applicantDto.studentId,
            academicSemester = applicantDto.academicSemester,
            age = applicantDto.age,
            availableTimes = applicantDto.availableTimes,
            documentAverageScore = applicantDto.documentAverageScore,
            interviewAverageScore = applicantDto.interviewAverageScore,
            partId = applicantDto.part.id,
            documentStatus = applicantDto.stageStatuses?.document,
            assignmentStatus = applicantDto.stageStatuses?.assignment,
            interviewStatus = applicantDto.stageStatuses?.interview,
            incubatingStatus = applicantDto.stageStatuses?.incubating,
            myDocumentEvaluationStatus = applicantDto.myDocumentEvaluationStatus,
            myInterviewEvaluationStatus = applicantDto.myInterviewEvaluationStatus,
            interviewQuestionnaireReady = applicantDto.interviewQuestionnaireReady,
        )
    }
}
