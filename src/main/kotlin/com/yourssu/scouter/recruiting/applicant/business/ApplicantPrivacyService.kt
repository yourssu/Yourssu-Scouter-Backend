package com.yourssu.scouter.recruiting.applicant.business

import com.yourssu.scouter.recruiting.support.business.exception.ApplicantAccessDeniedException
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantReader
import com.yourssu.scouter.recruiting.support.implement.PastSemesterPolicy
import com.yourssu.scouter.recruiting.applicant.business.dto.ApplicantDto

import org.springframework.stereotype.Service

data class ApplicantAccessScope(
    val isPrivileged: Boolean,
    val memberPartIds: Set<Long>,
)

@Service
class ApplicantPrivacyService(
    private val applicantReader: ApplicantReader,
    private val pastSemesterPolicy: PastSemesterPolicy,
) {

    fun filterAccessibleApplicants(scope: ApplicantAccessScope, applicantDtos: List<ApplicantDto>): List<ApplicantDto> {
        if (scope.isPrivileged) {
            return applicantDtos
        }
        return applicantDtos.filter { dto ->
            dto.part.id in scope.memberPartIds && !pastSemesterPolicy.isPast(dto.applicationSemester.toDomain())
        }
    }

    fun validateSemesterReadable(applicantId: Long, isPrivileged: Boolean) {
        val applicant = applicantReader.readById(applicantId)
        if (!isPrivileged && pastSemesterPolicy.isPast(applicant.applicationSemester)) {
            throw ApplicantAccessDeniedException("과거 학기 지원자의 정보를 조회할 권한이 없습니다.")
        }
    }
}
