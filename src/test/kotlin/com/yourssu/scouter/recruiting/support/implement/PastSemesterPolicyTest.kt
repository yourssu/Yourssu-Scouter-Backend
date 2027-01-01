package com.yourssu.scouter.recruiting.support.implement

import com.yourssu.scouter.masterdata.semester.implement.Semester
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate

@Suppress("NonAsciiCharacters")
class PastSemesterPolicyTest {

    private val policy = PastSemesterPolicy()

    @ParameterizedTest(name = "{1} 기준 {0} 학기의 과거 여부는 {2}")
    @CsvSource(
        "2026-2, 2026-12-31, false",
        "2026-2, 2027-01-01, true",
        "2027-1, 2026-12-31, false",
        "2027-1, 2027-06-30, false",
        "2027-1, 2027-07-01, true",
        "2025-2, 2026-01-01, true",
    )
    fun `오늘이 속한 학기보다 이전 학기만 과거로 본다`(semester: String, today: LocalDate, expected: Boolean) {
        assertThat(policy.isPast(Semester.of(semester), today)).isEqualTo(expected)
    }
}
