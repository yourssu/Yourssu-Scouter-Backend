package com.yourssu.scouter.recruiting.applicant.implement

import com.yourssu.scouter.mail.template.implement.RecipientInterview
import com.yourssu.scouter.recruiting.applicant.implement.fixture.ApplicantFixtureBuilder
import com.yourssu.scouter.recruiting.schedule.implement.ReadScheduleDto
import com.yourssu.scouter.recruiting.schedule.implement.ScheduleLocationType
import com.yourssu.scouter.recruiting.schedule.implement.ScheduleReader
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant

@Suppress("NonAsciiCharacters")
class ApplicantMailRecipientLookupTest {

    private val applicantReader = mock<ApplicantReader>()
    private val scheduleReader = mock<ScheduleReader>()
    private val lookup = ApplicantMailRecipientLookup(applicantReader, scheduleReader)

    @Test
    fun `지원자마다 자신의 면접 시작 시각과 장소만 담는다`() {
        val ids = listOf(1L, 2L, 3L)
        val first = Instant.parse("2027-03-05T05:00:00Z")
        val second = Instant.parse("2027-03-06T05:00:00Z")
        whenever(applicantReader.readByIds(ids))
            .thenReturn(ids.associateWith { ApplicantFixtureBuilder().id(it).build() })
        whenever(scheduleReader.readAllByApplicantIds(ids))
            .thenReturn(
                listOf(
                    schedule(1L, first, ScheduleLocationType.CLASS_ROOM, "101호"),
                    schedule(2L, first, ScheduleLocationType.CLASS_ROOM, "202호"),
                    schedule(2L, second, ScheduleLocationType.ONLINE),
                ),
            )

        val profiles = lookup.findByIds(ids)

        assertThat(profiles.mapValues { it.value.interviews }).isEqualTo(
            mapOf(
                1L to listOf(RecipientInterview(first, "101호")),
                2L to listOf(RecipientInterview(first, "202호"), RecipientInterview(second, "비대면")),
                3L to emptyList(),
            ),
        )
    }

    @ParameterizedTest
    @CsvSource(
        "CLUB_ROOM, , 학생회관 244호",
        "CLUB_ROOM, 101호, 학생회관 244호",
        "CLASS_ROOM, 101호, 101호",
        "CLASS_ROOM, , 강의실",
        "CLASS_ROOM, ' ', 강의실",
        "ONLINE, https://meet.example.com/a, https://meet.example.com/a",
        "ONLINE, , 비대면",
        "ONLINE, ' ', 비대면",
        "ETC, 학생회관 앞, 학생회관 앞",
        "ETC, , 기타",
        "ETC, ' ', 기타",
    )
    fun `면접 장소는 동방이면 고정된 주소로, 아니면 상세 장소로 표시하고 상세 장소가 없으면 장소 종류로 표시한다`(
        locationType: ScheduleLocationType,
        locationDetail: String?,
        expected: String,
    ) {
        whenever(applicantReader.readByIds(listOf(1L)))
            .thenReturn(mapOf(1L to ApplicantFixtureBuilder().id(1L).build()))
        whenever(scheduleReader.readAllByApplicantIds(listOf(1L)))
            .thenReturn(listOf(schedule(1L, Instant.parse("2027-03-05T05:00:00Z"), locationType, locationDetail)))

        val interviews = lookup.findByIds(listOf(1L)).getValue(1L).interviews

        assertThat(interviews.single().location).isEqualTo(expected)
    }

    private fun schedule(
        applicantId: Long,
        startTime: Instant,
        locationType: ScheduleLocationType,
        locationDetail: String? = null,
    ) = ReadScheduleDto(
        id = 1L,
        applicantId = applicantId,
        applicantName = "홍길동",
        part = "백엔드",
        startTime = startTime,
        endTime = startTime.plusSeconds(1800),
        locationType = locationType,
        locationDetail = locationDetail,
    )
}
