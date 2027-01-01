package com.yourssu.scouter.recruiting.applicant.business

import com.yourssu.scouter.recruiting.support.business.exception.ApplicantAccessDeniedException
import com.yourssu.scouter.recruiting.applicant.implement.Applicant
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantRepository
import com.yourssu.scouter.recruiting.support.implement.exception.ApplicantNotFoundException
import com.yourssu.scouter.recruiting.support.implement.PastSemesterPolicy

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class ApplicantAccessScope(
    val isPrivileged: Boolean,
    val memberPartIds: Set<Long>,
) {
    companion object {
        val PRIVILEGED = ApplicantAccessScope(isPrivileged = true, memberPartIds = emptySet())
    }
}

@Service
class ApplicantPrivacyService(
    private val applicantRepository: ApplicantRepository,
    private val pastSemesterPolicy: PastSemesterPolicy,
) {

    @Transactional(readOnly = true)
    fun validateAccessible(
        scope: ApplicantAccessScope,
        applicantId: Long,
        deniedMessage: String = "해당 지원자의 정보를 조회할 권한이 없습니다.",
    ) {
        val applicant = findApplicant(applicantId)
        val isAccessible = scope.isPrivileged ||
            (applicant.part.id!! in scope.memberPartIds && !pastSemesterPolicy.isPast(applicant.applicationSemester))
        if (!isAccessible) {
            throw ApplicantAccessDeniedException(deniedMessage)
        }
    }

    @Transactional(readOnly = true)
    fun validateSemesterReadable(applicantId: Long, isPrivileged: Boolean) {
        val applicant = findApplicant(applicantId)
        if (!isPrivileged && pastSemesterPolicy.isPast(applicant.applicationSemester)) {
            throw ApplicantAccessDeniedException("과거 학기 지원자의 정보를 조회할 권한이 없습니다.")
        }
    }

    private fun findApplicant(applicantId: Long): Applicant =
        applicantRepository.findById(applicantId) ?: throw ApplicantNotFoundException("지정한 지원자를 찾을 수 없습니다.")
}
