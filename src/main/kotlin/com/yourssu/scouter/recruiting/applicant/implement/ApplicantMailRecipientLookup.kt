package com.yourssu.scouter.recruiting.applicant.implement

import com.yourssu.scouter.mail.core.business.MailRecipientLookup
import com.yourssu.scouter.mail.core.business.MailRecipientProfile
import com.yourssu.scouter.recruiting.schedule.implement.ScheduleReader
import org.springframework.stereotype.Component

@Component
class ApplicantMailRecipientLookup(
    private val applicantReader: ApplicantReader,
    private val scheduleReader: ScheduleReader,
) : MailRecipientLookup {

    override fun findByIds(applicantIds: List<Long>): Map<Long, MailRecipientProfile> {
        val schedules = scheduleReader.readAllByApplicantIds(applicantIds).groupBy { it.applicantId }
        return applicantReader.readByIds(applicantIds).mapValues { (applicantId, applicant) ->
            MailRecipientProfile(
                email = applicant.email,
                attributes = applicant.toAttributeMap(),
                interviewStartTimes = schedules[applicantId].orEmpty().map { it.startTime },
            )
        }
    }
}
