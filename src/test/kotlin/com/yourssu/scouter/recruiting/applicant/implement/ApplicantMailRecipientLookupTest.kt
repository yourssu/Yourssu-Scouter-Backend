package com.yourssu.scouter.recruiting.applicant.implement

import com.yourssu.scouter.recruiting.applicant.implement.fixture.ApplicantFixtureBuilder
import com.yourssu.scouter.recruiting.schedule.implement.ReadScheduleDto
import com.yourssu.scouter.recruiting.schedule.implement.ScheduleReader
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant

@Suppress("NonAsciiCharacters")
class ApplicantMailRecipientLookupTest {

    private val applicantReader = mock<ApplicantReader>()
    private val scheduleReader = mock<ScheduleReader>()
    private val lookup = ApplicantMailRecipientLookup(applicantReader, scheduleReader)

    @Test
    fun `지원자마다 자신의 면접 시작 시각만 담는다`() {
        val ids = listOf(1L, 2L, 3L)
        val first = Instant.parse("2027-03-05T05:00:00Z")
        val second = Instant.parse("2027-03-06T05:00:00Z")
        whenever(applicantReader.readByIds(ids))
            .thenReturn(ids.associateWith { ApplicantFixtureBuilder().id(it).build() })
        whenever(scheduleReader.readAllByApplicantIds(ids))
            .thenReturn(listOf(schedule(1L, first), schedule(2L, first), schedule(2L, second)))

        val profiles = lookup.findByIds(ids)

        assertThat(profiles.mapValues { it.value.interviewStartTimes }).isEqualTo(
            mapOf(1L to listOf(first), 2L to listOf(first, second), 3L to emptyList()),
        )
    }

    private fun schedule(applicantId: Long, startTime: Instant) = ReadScheduleDto(
        id = 1L,
        applicantId = applicantId,
        applicantName = "홍길동",
        part = "백엔드",
        startTime = startTime,
        endTime = startTime.plusSeconds(1800),
    )
}
