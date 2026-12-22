package com.yourssu.scouter.recruiting.interview.application

import com.yourssu.scouter.auth.support.annotation.AuthUser
import com.yourssu.scouter.auth.support.resolver.AuthUserInfo
import com.yourssu.scouter.member.core.business.MemberPrivacyService
import com.yourssu.scouter.recruiting.applicant.business.ApplicantAccessScope
import com.yourssu.scouter.recruiting.applicant.business.ApplicantPrivacyService
import com.yourssu.scouter.recruiting.applicant.business.ApplicantService
import com.yourssu.scouter.recruiting.interview.business.InterviewCompletionService
import com.yourssu.scouter.recruiting.support.business.exception.ApplicantAccessDeniedException
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "리크루팅 면접 종료")
@RestController
class InterviewCompletionController(
    private val interviewCompletionService: InterviewCompletionService,
    private val applicantService: ApplicantService,
    private val applicantPrivacyService: ApplicantPrivacyService,
    private val memberPrivacyService: MemberPrivacyService,
) {

    @Operation(summary = "면접 종료", description = "지원자의 면접 진행을 완료 처리합니다. 이미 종료된 면접에 다시 호출해도 성공합니다.")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "종료 처리 성공"),
            ApiResponse(responseCode = "400", description = "면접 단계의 지원자가 아님"),
            ApiResponse(responseCode = "403", description = "해당 지원자의 정보를 수정할 권한이 없음"),
            ApiResponse(responseCode = "404", description = "지원자를 찾을 수 없음"),
        ],
    )
    @PostMapping("/applicants/{applicantId}/interviews/completion")
    fun complete(
        @AuthUser authUserInfo: AuthUserInfo,
        @PathVariable applicantId: Long,
    ): ResponseEntity<Unit> {
        requireAccessible(applicantId, authUserInfo.userId)

        interviewCompletionService.complete(applicantId)
        return ResponseEntity.noContent().build()
    }

    private fun requireAccessible(applicantId: Long, userId: Long) {
        val applicantDto = applicantService.readById(applicantId)
        val isPrivileged = memberPrivacyService.isPrivilegedUser(userId)
        val memberPartIds = if (isPrivileged) emptySet() else memberPrivacyService.getMemberPartIds(userId)
        val scope = ApplicantAccessScope(isPrivileged, memberPartIds)

        if (applicantPrivacyService.filterAccessibleApplicants(scope, listOf(applicantDto)).isEmpty()) {
            throw ApplicantAccessDeniedException("해당 지원자의 정보를 수정할 권한이 없습니다.")
        }
    }
}
