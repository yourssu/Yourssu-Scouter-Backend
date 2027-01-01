package com.yourssu.scouter.recruiting.schedule.storage

import com.yourssu.scouter.recruiting.schedule.implement.ScheduleLocationType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface JpaScheduleRepository : JpaRepository<ScheduleEntity, Long> {
    fun findAllByPartId(partId: Long): List<ScheduleEntity>

    @Query(
        """
        SELECT new com.yourssu.scouter.recruiting.schedule.storage.ScheduleWithNames(
            s.id, a.id, a.name, p.name, s.startTime, s.endTime, s.locationType, s.locationDetail
        )
        FROM ScheduleEntity s
        JOIN s.part p
        JOIN s.applicant a
        WHERE s.part.id = :partId
    """,
    )
    fun findAllWithNamesByPartId(partId: Long): List<ScheduleWithNames>

    @Query(
        """
        SELECT new com.yourssu.scouter.recruiting.schedule.storage.ScheduleWithNames(
            s.id, a.id, a.name, p.name, s.startTime, s.endTime, s.locationType, s.locationDetail
        )
        FROM ScheduleEntity s
        JOIN s.part p
        JOIN s.applicant a
        """,
    )
    fun findAllWithNames(): List<ScheduleWithNames>

    @Query(
        """
        SELECT new com.yourssu.scouter.recruiting.schedule.storage.ScheduleWithNames(
            s.id, a.id, a.name, p.name, s.startTime, s.endTime, s.locationType, s.locationDetail
        )
        FROM ScheduleEntity s
        JOIN s.part p
        JOIN s.applicant a
        WHERE a.id IN :applicantIds
        """,
    )
    fun findAllWithNamesByApplicantIds(applicantIds: List<Long>): List<ScheduleWithNames>

    @Query("SELECT s.applicant.id FROM ScheduleEntity s WHERE s.id = :scheduleId")
    fun findApplicantIdById(scheduleId: Long): Long?

    fun deleteAllByIdIn(ids: List<Long>)

    fun deleteAllByApplicantId(applicantId: Long)

    @Modifying
    @Query(
        """
        UPDATE ScheduleEntity s
        SET s.locationType = :locationType,
            s.locationDetail = :locationDetail
        WHERE s.id = :scheduleId
        """,
    )
    fun updateLocationById(
        scheduleId: Long,
        locationType: ScheduleLocationType,
        locationDetail: String?,
    ): Int
}
