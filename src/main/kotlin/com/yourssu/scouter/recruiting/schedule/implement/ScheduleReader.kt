package com.yourssu.scouter.recruiting.schedule.implement

import org.springframework.stereotype.Component

@Component
class ScheduleReader(
    private val scheduleRepository: ScheduleRepository,
) {
    fun readAllByPartId(partId: Long) : List<ReadScheduleDto> {
        return scheduleRepository.findAllByPartId(partId)
    }

    fun readAll() : List<ReadScheduleDto> {
        return scheduleRepository.findAll()
    }

    fun readAllByApplicantIds(applicantIds: List<Long>): List<ReadScheduleDto> {
        return scheduleRepository.findAllByApplicantIds(applicantIds)
    }

    fun findApplicantIdById(id: Long): Long? = scheduleRepository.findApplicantIdById(id)
}