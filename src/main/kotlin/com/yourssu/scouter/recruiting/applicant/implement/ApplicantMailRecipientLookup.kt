package com.yourssu.scouter.recruiting.applicant.implement

import com.yourssu.scouter.mail.core.business.MailRecipientLookup
import com.yourssu.scouter.mail.core.business.MailRecipientProfile
import com.yourssu.scouter.mail.template.implement.RecipientInterview
import com.yourssu.scouter.recruiting.schedule.implement.ReadScheduleDto
import com.yourssu.scouter.recruiting.schedule.implement.ScheduleLocationType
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
                interviews = schedules[applicantId].orEmpty().map {
                    RecipientInterview(startTime = it.startTime, location = it.toLocationText())
                },
            )
        }
    }

    private fun ReadScheduleDto.toLocationText(): String =
        when (locationType) {
            // 동방은 화면에서 상세 장소를 보여주지 않으므로 남아 있는 값을 무시한다
            ScheduleLocationType.CLUB_ROOM -> "학생회관 244호"
            ScheduleLocationType.CLASS_ROOM -> locationDetailOr("강의실")
            ScheduleLocationType.ONLINE -> locationDetailOr("비대면")
            ScheduleLocationType.ETC -> locationDetailOr("기타")
        }

    private fun ReadScheduleDto.locationDetailOr(default: String): String =
        locationDetail?.takeIf { it.isNotBlank() } ?: default
}
