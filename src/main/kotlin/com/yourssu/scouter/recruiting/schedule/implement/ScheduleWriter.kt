package com.yourssu.scouter.recruiting.schedule.implement

import org.springframework.stereotype.Component

@Component
class ScheduleWriter(
    private val scheduleRepository: ScheduleRepository,
) {
    fun writeAll(schedules: List<Schedule>) {
        scheduleRepository.saveAll(schedules)
    }

    fun deleteAll(ids: List<Long>) = scheduleRepository.deleteAllInBatch(ids)

    fun deleteAllByApplicantId(applicantId: Long) = scheduleRepository.deleteAllByApplicantId(applicantId)

    fun updateLocationById(
        scheduleId: Long,
        locationType: ScheduleLocationType,
        locationDetail: String?,
    ) {
        scheduleRepository.updateLocationById(scheduleId, locationType, locationDetail)
    }
}
