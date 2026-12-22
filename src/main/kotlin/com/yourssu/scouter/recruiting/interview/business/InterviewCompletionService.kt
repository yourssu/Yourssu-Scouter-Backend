package com.yourssu.scouter.recruiting.interview.business

import com.yourssu.scouter.recruiting.applicant.implement.ApplicantRepository
import com.yourssu.scouter.recruiting.support.implement.exception.ApplicantNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class InterviewCompletionService(
    private val applicantRepository: ApplicantRepository,
) {

    @Transactional
    fun complete(applicantId: Long) {
        val applicant = applicantRepository.findById(applicantId)
            ?: throw ApplicantNotFoundException("지정한 지원자를 찾을 수 없습니다.")

        applicantRepository.save(applicant.completeInterview(Instant.now()))
    }
}
