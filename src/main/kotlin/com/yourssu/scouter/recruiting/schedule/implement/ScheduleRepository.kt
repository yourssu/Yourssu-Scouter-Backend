package com.yourssu.scouter.recruiting.schedule.implement

interface ScheduleRepository {
    fun saveAll(schedules: List<Schedule>)

    fun findAll(): List<ReadScheduleDto>

    fun findAllByPartId(partId: Long): List<ReadScheduleDto>

    fun findAllByApplicantIds(applicantIds: List<Long>): List<ReadScheduleDto>

    fun deleteAllInBatch(ids: List<Long>)

    fun deleteAllByApplicantId(applicantId: Long)

    fun findApplicantIdById(id: Long): Long?

    fun updateLocationById(
        scheduleId: Long,
        locationType: ScheduleLocationType,
        locationDetail: String?,
    )
}
