package com.yourssu.scouter.recruiting.schedule.implement

interface ScheduleRepository {
    fun saveAll(schedules: List<Schedule>)

    fun findAll(): List<ReadScheduleDto>

    fun findAllByPartId(partId: Long): List<ReadScheduleDto>

    fun findAllByApplicantIds(applicantIds: List<Long>): List<ReadScheduleDto>

    fun deleteAllByPartId(partId: Long): Int

    fun deleteAllInBatch(ids: List<Long>)

    fun deleteAllByApplicantId(applicantId: Long)

    fun existsById(id: Long): Boolean

    fun updateLocationById(
        scheduleId: Long,
        locationType: ScheduleLocationType,
        locationDetail: String?,
    )
}
