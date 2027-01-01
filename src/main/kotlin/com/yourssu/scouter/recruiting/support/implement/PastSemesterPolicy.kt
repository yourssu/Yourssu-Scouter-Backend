package com.yourssu.scouter.recruiting.support.implement

import com.yourssu.scouter.masterdata.semester.implement.Semester
import com.yourssu.scouter.recruiting.support.implement.exception.PastSemesterReadOnlyException
import org.springframework.stereotype.Component
import java.time.LocalDate

/**
 * 과거 리크루팅 학기를 판정한다. 과거 학기의 지원자 정보는 관리자만 조회할 수 있고, 아무도 수정할 수 없다.
 *
 * 현재 리크루팅 학기는 오늘이 속한 학기다. 다음 학기 지원자를 미리 받을 수 있으므로 미래 학기는 과거로 보지 않는다.
 */
@Component
class PastSemesterPolicy {

    fun isPast(semester: Semester, today: LocalDate = LocalDate.now()): Boolean = semester < Semester.of(today)

    fun validateEditable(semester: Semester) {
        if (isPast(semester)) {
            throw PastSemesterReadOnlyException("과거 학기의 지원자 정보는 수정할 수 없습니다.")
        }
    }
}
