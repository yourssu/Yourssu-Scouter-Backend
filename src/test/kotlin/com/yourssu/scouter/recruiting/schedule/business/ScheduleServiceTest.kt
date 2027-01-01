package com.yourssu.scouter.recruiting.schedule.business

import com.yourssu.scouter.recruiting.support.implement.PastSemesterPolicy
import com.yourssu.scouter.recruiting.schedule.business.dto.CreateScheduleCommand

import com.yourssu.scouter.recruiting.schedule.business.dto.UpdateScheduleLocationCommand

import com.yourssu.scouter.recruiting.applicant.implement.ApplicantReader
import com.yourssu.scouter.recruiting.applicant.implement.ApplicantState
import com.yourssu.scouter.recruiting.applicant.implement.fixture.ApplicantFixtureBuilder
import com.yourssu.scouter.recruiting.schedule.implement.*
import com.yourssu.scouter.recruiting.support.implement.exception.ApplicantNotFoundException
import com.yourssu.scouter.masterdata.part.implement.fixture.PartFixtureBuilder
import com.yourssu.scouter.masterdata.part.implement.PartReader
import com.yourssu.scouter.masterdata.support.exception.PartNotFoundException
import org.assertj.core.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.whenever
import java.time.Instant
import java.time.temporal.ChronoUnit

@Suppress("NonAsciiCharacters")
class ScheduleServiceTest {
    private lateinit var scheduleService: ScheduleService
    private lateinit var scheduleWriter: ScheduleWriter
    private lateinit var scheduleReader: ScheduleReader
    private lateinit var partReader: PartReader
    private lateinit var applicantReader: ApplicantReader
    private lateinit var autoScheduleGenerator: AutoScheduleGenerator

    private val futureTime = Instant.now().plus(7L, ChronoUnit.DAYS)

    @BeforeEach
    fun setUp() {
        scheduleWriter = mock(ScheduleWriter::class.java)
        scheduleReader = mock(ScheduleReader::class.java)
        partReader = mock(PartReader::class.java)
        applicantReader = mock(ApplicantReader::class.java)
        autoScheduleGenerator = mock(AutoScheduleGenerator::class.java)

        scheduleService =
            ScheduleService(
                scheduleWriter,
                scheduleReader,
                partReader,
                applicantReader,
                autoScheduleGenerator,
                mock(PastSemesterPolicy::class.java),
            )

        whenever(applicantReader.readByIds(any())).thenAnswer { invocation ->
            invocation.getArgument<List<Long>>(0).associateWith { ApplicantFixtureBuilder().id(it).build() }
        }
    }

    @Nested
    @DisplayName("createSchedules 메서드는")
    inner class CreateSchedulesTests {
        @Test
        fun `정상적인 스케줄 생성 요청시 스케줄을 저장한다`() {
            // given
            val partId = 1L
            val applicantId = 100L
            val command =
                CreateScheduleCommand(
                    applicantId = applicantId,
                    startTime = futureTime,
                    endTime = futureTime.plus(1, ChronoUnit.HOURS),
                    partId = partId,
                    locationType = ScheduleLocationType.CLUB_ROOM,
                )

            val part =
                PartFixtureBuilder()
                    .id(partId)
                    .build()
            val applicant =
                ApplicantFixtureBuilder()
                    .id(applicantId)
                    .build()

            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId))).thenReturn(listOf(applicant))
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.createSchedules(listOf(command))

            // then
            val captor = argumentCaptor<List<Schedule>>()
            verify(scheduleWriter).writeAll(captor.capture())

            val savedSchedules = captor.firstValue
            assertThat(savedSchedules).hasSize(1)
            assertThat(savedSchedules[0].applicant.id).isEqualTo(applicantId)
            assertThat(savedSchedules[0].part.id).isEqualTo(partId)
            assertThat(savedSchedules[0].startTime).isEqualTo(futureTime)
        }

        @Test
        fun `장소 정보와 함께 스케줄 생성 요청시 장소 정보가 포함되어 저장된다`() {
            // given
            val partId = 1L
            val applicantId = 100L
            val command =
                CreateScheduleCommand(
                    applicantId = applicantId,
                    startTime = futureTime,
                    endTime = futureTime.plus(1, ChronoUnit.HOURS),
                    partId = partId,
                    locationType = ScheduleLocationType.ONLINE,
                    locationDetail = "Zoom 링크",
                )

            val part = PartFixtureBuilder().id(partId).build()
            val applicant = ApplicantFixtureBuilder().id(applicantId).build()

            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId))).thenReturn(listOf(applicant))
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.createSchedules(listOf(command))

            // then
            val captor = argumentCaptor<List<Schedule>>()
            verify(scheduleWriter).writeAll(captor.capture())

            val savedSchedules = captor.firstValue
            assertThat(savedSchedules).hasSize(1)
            assertThat(savedSchedules[0].locationType).isEqualTo(ScheduleLocationType.ONLINE)
            assertThat(savedSchedules[0].locationDetail).isEqualTo("Zoom 링크")
        }

        @Test
        fun `같은 파트의 같은 시간에 지원자가 여러 명이어도 모두 저장한다`() {
            // given
            val partId = 1L
            val applicantId1 = 100L
            val applicantId2 = 101L
            val sameTime = futureTime

            val commands =
                listOf(
                    CreateScheduleCommand(
                        applicantId1,
                        sameTime,
                        sameTime.plus(1, ChronoUnit.HOURS),
                        partId,
                        ScheduleLocationType.CLUB_ROOM,
                    ),
                    CreateScheduleCommand(
                        applicantId2,
                        sameTime,
                        sameTime.plus(1, ChronoUnit.HOURS),
                        partId,
                        ScheduleLocationType.CLUB_ROOM,
                    ),
                )

            val part = PartFixtureBuilder().id(partId).build()
            val applicant1 =
                ApplicantFixtureBuilder()
                    .id(applicantId1)
                    .part(part)
                    .build()
            val applicant2 =
                ApplicantFixtureBuilder()
                    .id(applicantId2)
                    .part(part)
                    .build()

            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId1, applicantId2)))
                .thenReturn(listOf(applicant1, applicant2))
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.createSchedules(commands)

            // then
            val captor = argumentCaptor<List<Schedule>>()
            verify(scheduleWriter).writeAll(captor.capture())

            val savedSchedules = captor.firstValue
            assertThat(savedSchedules).hasSize(2)
            assertThat(savedSchedules.map { it.applicant.id })
                .containsExactlyInAnyOrder(applicantId1, applicantId2)
            assertThat(savedSchedules.map { it.startTime }).containsOnly(sameTime)
        }

        @Test
        fun `존재하지 않는 파트 ID로 스케줄 생성시 예외가 발생한다`() {
            // given
            val invalidPartId = 999L
            val applicantId = 100L
            val command =
                CreateScheduleCommand(
                    applicantId,
                    futureTime,
                    futureTime.plus(1, ChronoUnit.HOURS),
                    invalidPartId,
                    ScheduleLocationType.CLUB_ROOM,
                )

            whenever(partReader.readAllByIds(listOf(invalidPartId))).thenReturn(emptyList())
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId))).thenReturn(
                listOf(
                    ApplicantFixtureBuilder()
                        .id(applicantId)
                        .build(),
                ),
            )

            // when and then
            assertThatThrownBy {
                scheduleService.createSchedules(listOf(command))
            }.isInstanceOf(PartNotFoundException::class.java)
                .hasMessageContaining("파트를 찾을 수 없습니다")
        }

        @Test
        fun `존재하지 않는 지원자 ID로 스케줄 생성시 예외가 발생한다`() {
            // given
            val partId = 1L
            val invalidApplicantId = 999L
            val command =
                CreateScheduleCommand(
                    invalidApplicantId,
                    futureTime,
                    futureTime.plus(1, ChronoUnit.HOURS),
                    partId,
                    ScheduleLocationType.CLUB_ROOM,
                )

            val part = PartFixtureBuilder().id(partId).build()
            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(invalidApplicantId))).thenReturn(emptyList())

            // when and then
            assertThatThrownBy {
                scheduleService.createSchedules(listOf(command))
            }.isInstanceOf(ApplicantNotFoundException::class.java)
                .hasMessageContaining("지원자 정보를 찾을 수 없습니다")
        }
    }

    @Nested
    @DisplayName("readSchedules 메서드는")
    inner class ReadSchedulesTests {
        @Test
        fun `파트 ID가 null이면 전체 목록을 조회한다`() {
            // given
            val schedules =
                listOf(
                    ReadScheduleDto(
                        id = 1L,
                        applicantId = 1L,
                        applicantName = "홍길동",
                        part = "백엔드",
                        startTime = futureTime,
                        endTime = futureTime.plus(1, ChronoUnit.HOURS),
                    ),
                    ReadScheduleDto(
                        id = 2L,
                        applicantId = 2L,
                        applicantName = "김철수",
                        part = "백엔드",
                        startTime = futureTime.plus(1, ChronoUnit.HOURS),
                        endTime = futureTime.plus(2, ChronoUnit.HOURS),
                    ),
                )

            whenever(scheduleReader.readAll()).thenReturn(schedules)

            // when
            val result = scheduleService.readSchedules(null, includePastSemesters = true)

            // then
            assertThat(result).hasSize(2)
            assertThat(result[0].name).isEqualTo("홍길동")
            assertThat(result[1].name).isEqualTo("김철수")
            assertThat(result).allMatch { it.part == "백엔드" }
        }

        @Test
        fun `파트 ID로 스케줄 목록을 조회한다`() {
            // given
            val partId = 1L
            val schedules =
                listOf(
                    ReadScheduleDto(
                        id = 1L,
                        applicantId = 1L,
                        applicantName = "홍길동",
                        part = "백엔드",
                        startTime = futureTime,
                        endTime = futureTime.plus(1, ChronoUnit.HOURS),
                    ),
                    ReadScheduleDto(
                        id = 2L,
                        applicantId = 2L,
                        applicantName = "김철수",
                        part = "백엔드",
                        startTime = futureTime.plus(1, ChronoUnit.HOURS),
                        endTime = futureTime.plus(2, ChronoUnit.HOURS),
                    ),
                )

            whenever(scheduleReader.readAllByPartId(partId)).thenReturn(schedules)

            // when
            val result = scheduleService.readSchedules(partId, includePastSemesters = true)

            // then
            assertThat(result).hasSize(2)
            assertThat(result[0].name).isEqualTo("홍길동")
            assertThat(result[1].name).isEqualTo("김철수")
            assertThat(result).allMatch { it.part == "백엔드" }
        }

        @Test
        fun `해당 파트에 스케줄이 없으면 빈 리스트를 반환한다`() {
            // given
            val partId = 1L
            whenever(scheduleReader.readAllByPartId(partId)).thenReturn(emptyList())

            // when
            val result = scheduleService.readSchedules(partId, includePastSemesters = true)

            // then
            assertThat(result).isEmpty()
        }
    }

    @Nested
    @DisplayName("autoGenerateSchedules 메서드는")
    inner class AutoGenerateSchedulesTests {
        @Test
        fun `UNDER_REVIEW 상태의 지원자만 조회하여 스케줄을 생성한다`() {
            // given
            val partId = 1L
            val strategy = "MAX"
            val duration = 30L
            val size = 5

            val underReviewApplicants =
                listOf(
                    ApplicantFixtureBuilder()
                        .id(1L)
                        .name("심사중A")
                        .state(ApplicantState.UNDER_REVIEW)
                        .build(),
                    ApplicantFixtureBuilder()
                        .id(2L)
                        .name("심사중B")
                        .state(ApplicantState.UNDER_REVIEW)
                        .build(),
                )

            whenever(applicantReader.readByPartIdUnderReview(partId)).thenReturn(underReviewApplicants)
            whenever(autoScheduleGenerator.generateSchedules(any(), any(), any(), any()))
                .thenReturn(emptyList())

            // when
            scheduleService.autoGenerateSchedules(partId, strategy, duration, size)

            // then
            verify(applicantReader).readByPartIdUnderReview(partId)
            verify(applicantReader, never()).readByPartId(partId)
        }

        @Test
        fun `해당 파트에 UNDER_REVIEW 지원자가 없으면 빈 리스트로 스케줄을 생성한다`() {
            // given
            val partId = 1L
            whenever(applicantReader.readByPartIdUnderReview(partId)).thenReturn(emptyList())
            whenever(autoScheduleGenerator.generateSchedules(any(), any(), any(), any()))
                .thenReturn(emptyList())

            // when
            val result = scheduleService.autoGenerateSchedules(partId, "MAX", 30L, 5)

            // then
            assertThat(result).isEmpty()
            verify(applicantReader).readByPartIdUnderReview(partId)
        }

        @Test
        fun `전달받은 파라미터를 autoScheduleGenerator에 올바르게 전달한다`() {
            // given
            val partId = 1L
            val strategy = "MIN"
            val duration = 45L
            val size = 3

            val applicants =
                listOf(
                    ApplicantFixtureBuilder().id(1L).state(ApplicantState.UNDER_REVIEW).build(),
                )

            whenever(applicantReader.readByPartIdUnderReview(partId)).thenReturn(applicants)
            whenever(autoScheduleGenerator.generateSchedules(any(), any(), any(), any()))
                .thenReturn(emptyList())

            // when
            scheduleService.autoGenerateSchedules(partId, strategy, duration, size)

            // then
            verify(autoScheduleGenerator).generateSchedules(
                applicants,
                strategy,
                size,
                java.time.Duration.ofMinutes(duration),
            )
        }
    }

    @Nested
    @DisplayName("deleteByPart 메서드는")
    inner class DeleteByPartTest {
        @Test
        fun `정상적으로 파트가 일치하는 모든 스케줄을 삭제한다`() {
            // given
            val partId = 1L
            val part = PartFixtureBuilder().id(partId).build()
            whenever(partReader.readById(any())).thenReturn(part)
            // when and then
            assertThatCode { scheduleService.deleteByPart(1L) }.doesNotThrowAnyException()
        }

        @Test
        fun `없는 파트 정보로 시도할 경우 예외가 발생한다`() {
            // given
            val partId = 1L
            doThrow(PartNotFoundException::class.java).whenever(partReader).readById(partId)
            // when and then
            assertThatThrownBy { scheduleService.deleteByPart(partId) }
                .isInstanceOf(PartNotFoundException::class.java)
        }
    }

    @Nested
    @DisplayName("updateByPart 메서드는")
    inner class UpdateByPartTest {
        @Test
        fun `기존에 없던 스케줄은 생성한다`() {
            // given
            val partId = 1L
            val applicantId1 = 100L
            val applicantId2 = 101L
            val time1 = futureTime
            val time2 = futureTime.plus(1, ChronoUnit.HOURS)

            val part = PartFixtureBuilder().id(partId).build()
            val applicant1 = ApplicantFixtureBuilder().id(applicantId1).part(part).build()
            val applicant2 = ApplicantFixtureBuilder().id(applicantId2).part(part).build()

            // 기존: 10:00-지원자A
            val existingSchedules =
                listOf(
                    ReadScheduleDto(
                        id = 1L,
                        applicantId = applicantId1,
                        applicantName = "지원자A",
                        part = "백엔드",
                        startTime = time1,
                        endTime = time1.plus(1, ChronoUnit.HOURS),
                    ),
                )

            // 요청: 10:00-지원자A, 11:00-지원자B
            val commands =
                listOf(
                    CreateScheduleCommand(applicantId1, time1, time1.plus(1, ChronoUnit.HOURS), partId, ScheduleLocationType.CLUB_ROOM),
                    CreateScheduleCommand(applicantId2, time2, time2.plus(1, ChronoUnit.HOURS), partId, ScheduleLocationType.CLUB_ROOM),
                )

            whenever(scheduleReader.readAllByPartId(partId)).thenReturn(existingSchedules)
            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId1, applicantId2)))
                .thenReturn(listOf(applicant1, applicant2))
            doNothing().whenever(scheduleWriter).deleteAll(any())
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.updateByPart(partId, commands)

            // then
            val createCaptor = argumentCaptor<List<Schedule>>()
            // 삭제는 아예 호출이 되지 않아야 함
            verify(scheduleWriter, never()).deleteAll(anyList())
            verify(scheduleWriter).writeAll(createCaptor.capture())

            // 생성은 11:00-B만
            val created = createCaptor.firstValue
            assertThat(created).hasSize(1)
            assertThat(created[0].applicant.id).isEqualTo(applicantId2)
            assertThat(created[0].startTime).isEqualTo(time2)
        }

        @Test
        fun `사라진 스케줄은 삭제한다`() {
            // given
            val partId = 1L
            val applicantId1 = 100L
            val applicantId2 = 101L
            val time1 = futureTime
            val time2 = futureTime.plus(1, ChronoUnit.HOURS)

            val part = PartFixtureBuilder().id(partId).build()
            val applicant1 = ApplicantFixtureBuilder().id(applicantId1).part(part).build()

            // 기존: 10:00-지원자A, 11:00-지원자B
            val existingSchedules =
                listOf(
                    ReadScheduleDto(
                        id = 1L,
                        applicantId = applicantId1,
                        applicantName = "지원자A",
                        part = "백엔드",
                        startTime = time1,
                        endTime = time1.plus(1, ChronoUnit.HOURS),
                    ),
                    ReadScheduleDto(
                        id = 2L,
                        applicantId = applicantId2,
                        applicantName = "지원자B",
                        part = "백엔드",
                        startTime = time2,
                        endTime = time2.plus(1, ChronoUnit.HOURS),
                    ),
                )

            // 요청: 10:00-지원자A만
            val commands =
                listOf(
                    CreateScheduleCommand(applicantId1, time1, time1.plus(1, ChronoUnit.HOURS), partId, ScheduleLocationType.CLUB_ROOM),
                )

            whenever(scheduleReader.readAllByPartId(partId)).thenReturn(existingSchedules)
            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId1)))
                .thenReturn(listOf(applicant1))
            doNothing().whenever(scheduleWriter).deleteAll(any())
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.updateByPart(partId, commands)

            // then
            val deleteCaptor = argumentCaptor<List<Long>>()
            verify(scheduleWriter).deleteAll(deleteCaptor.capture())
            // 생성은 아예 호출되지 않아야 함
            verify(scheduleWriter, never()).writeAll(anyList())

            // 11:00-B 삭제
            assertThat(deleteCaptor.firstValue).containsExactly(2L)
        }

        @Test
        fun `같은 시간대에 다른 면접자면 삭제 후 생성한다`() {
            // given
            val partId = 1L
            val applicantId1 = 100L
            val applicantId2 = 101L
            val time = futureTime

            val part = PartFixtureBuilder().id(partId).build()
            val applicant2 = ApplicantFixtureBuilder().id(applicantId2).part(part).build()

            // 기존: 10:00-지원자A
            val existingSchedules =
                listOf(
                    ReadScheduleDto(
                        id = 1L,
                        applicantId = applicantId1,
                        applicantName = "지원자A",
                        part = "백엔드",
                        startTime = time,
                        endTime = time.plus(1, ChronoUnit.HOURS),
                    ),
                )

            // 요청: 10:00-지원자B (같은 시간, 다른 면접자)
            val commands =
                listOf(
                    CreateScheduleCommand(applicantId2, time, time.plus(1, ChronoUnit.HOURS), partId, ScheduleLocationType.CLUB_ROOM),
                )

            whenever(scheduleReader.readAllByPartId(partId)).thenReturn(existingSchedules)
            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId2)))
                .thenReturn(listOf(applicant2))
            doNothing().whenever(scheduleWriter).deleteAll(any())
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.updateByPart(partId, commands)

            // then
            val deleteCaptor = argumentCaptor<List<Long>>()
            val createCaptor = argumentCaptor<List<Schedule>>()
            verify(scheduleWriter).deleteAll(deleteCaptor.capture())
            verify(scheduleWriter).writeAll(createCaptor.capture())

            // 기존 10:00-A 삭제
            assertThat(deleteCaptor.firstValue).containsExactly(1L)

            // 새로운 10:00-B 생성
            val created = createCaptor.firstValue
            assertThat(created).hasSize(1)
            assertThat(created[0].applicant.id).isEqualTo(applicantId2)
            assertThat(created[0].startTime).isEqualTo(time)
        }

        @Test
        fun `같은 시간대 같은 면접자면 유지한다`() {
            // given
            val partId = 1L
            val applicantId = 100L
            val time = futureTime

            val part = PartFixtureBuilder().id(partId).build()
            val applicant = ApplicantFixtureBuilder().id(applicantId).part(part).build()

            // 기존: 10:00-지원자A
            val existingSchedules =
                listOf(
                    ReadScheduleDto(
                        id = 1L,
                        applicantId = applicantId,
                        applicantName = "지원자A",
                        part = "백엔드",
                        startTime = time,
                        endTime = time.plus(1, ChronoUnit.HOURS),
                    ),
                )

            // 요청: 10:00-지원자A (같은 시간, 같은 면접자)
            val commands =
                listOf(
                    CreateScheduleCommand(applicantId, time, time.plus(1, ChronoUnit.HOURS), partId, ScheduleLocationType.CLUB_ROOM),
                )

            whenever(scheduleReader.readAllByPartId(partId)).thenReturn(existingSchedules)
            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId)))
                .thenReturn(listOf(applicant))
            doNothing().whenever(scheduleWriter).deleteAll(any())
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.updateByPart(partId, commands)

            // then
            // 삭제도 생성도 없어야 함 (유지)
            verify(scheduleWriter, never()).deleteAll(anyList())
            verify(scheduleWriter, never()).writeAll(anyList())
        }

        @Test
        fun `같은 시간대에 여러 스케줄이 있어도 유실 없이 diff한다`() {
            // given
            val partId = 1L
            val applicantId1 = 100L
            val applicantId2 = 101L
            val applicantId3 = 102L
            val time = futureTime

            val part = PartFixtureBuilder().id(partId).build()
            val applicant1 = ApplicantFixtureBuilder().id(applicantId1).part(part).build()
            val applicant3 = ApplicantFixtureBuilder().id(applicantId3).part(part).build()

            // 기존: 같은 시간에 지원자A, 지원자B 2건
            val existingSchedules =
                listOf(
                    ReadScheduleDto(
                        id = 1L,
                        applicantId = applicantId1,
                        applicantName = "지원자A",
                        part = "백엔드",
                        startTime = time,
                        endTime = time.plus(1, ChronoUnit.HOURS),
                    ),
                    ReadScheduleDto(
                        id = 2L,
                        applicantId = applicantId2,
                        applicantName = "지원자B",
                        part = "백엔드",
                        startTime = time,
                        endTime = time.plus(1, ChronoUnit.HOURS),
                    ),
                )

            // 요청: 같은 시간에 지원자A(유지), 지원자C(신규). 지원자B는 빠짐
            val commands =
                listOf(
                    CreateScheduleCommand(applicantId1, time, time.plus(1, ChronoUnit.HOURS), partId, ScheduleLocationType.CLUB_ROOM),
                    CreateScheduleCommand(applicantId3, time, time.plus(1, ChronoUnit.HOURS), partId, ScheduleLocationType.CLUB_ROOM),
                )

            whenever(scheduleReader.readAllByPartId(partId)).thenReturn(existingSchedules)
            whenever(partReader.readAllByIds(listOf(partId))).thenReturn(listOf(part))
            whenever(applicantReader.readByIdsWithoutAvailableTimes(listOf(applicantId1, applicantId3)))
                .thenReturn(listOf(applicant1, applicant3))
            doNothing().whenever(scheduleWriter).deleteAll(any())
            doNothing().whenever(scheduleWriter).writeAll(any())

            // when
            scheduleService.updateByPart(partId, commands)

            // then
            val deleteCaptor = argumentCaptor<List<Long>>()
            val createCaptor = argumentCaptor<List<Schedule>>()
            verify(scheduleWriter).deleteAll(deleteCaptor.capture())
            verify(scheduleWriter).writeAll(createCaptor.capture())

            // 지원자B만 삭제되고 지원자A는 유지된다
            assertThat(deleteCaptor.firstValue).containsExactly(2L)

            // 지원자C만 새로 생성된다
            val created = createCaptor.firstValue
            assertThat(created).hasSize(1)
            assertThat(created[0].applicant.id).isEqualTo(applicantId3)
        }
    }

    @Nested
    @DisplayName("updateLocation 메서드는")
    inner class UpdateLocationTest {
        @Test
        fun `존재하는 스케줄이면 장소를 변경한다`() {
            // given
            val scheduleId = 1L
            val command =
                UpdateScheduleLocationCommand(
                    scheduleId = scheduleId,
                    locationType = ScheduleLocationType.ONLINE,
                    locationDetail = "Zoom",
                )
            whenever(scheduleReader.findApplicantIdById(scheduleId)).thenReturn(1L)
            whenever(applicantReader.readById(1L)).thenReturn(ApplicantFixtureBuilder().id(1L).build())

            // when
            scheduleService.updateLocation(command)

            // then
            verify(scheduleWriter).updateLocationById(scheduleId, ScheduleLocationType.ONLINE, "Zoom")
        }

        @Test
        fun `존재하지 않는 스케줄이면 예외가 발생한다`() {
            // given
            val scheduleId = 999L
            val command =
                UpdateScheduleLocationCommand(
                    scheduleId = scheduleId,
                    locationType = ScheduleLocationType.CLUB_ROOM,
                    locationDetail = null,
                )
            whenever(scheduleReader.findApplicantIdById(scheduleId)).thenReturn(null)

            // when and then
            assertThatThrownBy { scheduleService.updateLocation(command) }
                .isInstanceOf(com.yourssu.scouter.recruiting.support.implement.exception.ScheduleNotFoundException::class.java)
        }
    }
}
