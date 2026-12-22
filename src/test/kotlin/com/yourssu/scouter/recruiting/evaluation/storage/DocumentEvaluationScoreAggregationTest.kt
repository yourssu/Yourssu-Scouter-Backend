package com.yourssu.scouter.recruiting.evaluation.storage

import com.yourssu.scouter.recruiting.evaluation.implement.DocumentEvaluation
import com.yourssu.scouter.recruiting.evaluation.implement.DocumentEvaluationItem
import com.yourssu.scouter.recruiting.evaluation.implement.DocumentResult
import com.yourssu.scouter.support.QueryCounter
import jakarta.persistence.EntityManagerFactory
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager
import org.springframework.context.annotation.Import
import java.time.Instant

/** 지원자 목록의 서류 평균 점수 집계 쿼리: 정확성 + 쿼리 수 고정. */
@DataJpaTest(properties = ["spring.jpa.properties.hibernate.generate_statistics=true"])
@Import(DocumentEvaluationRepositoryImpl::class)
@Suppress("NonAsciiCharacters")
class DocumentEvaluationScoreAggregationTest {

    @Autowired
    lateinit var repository: DocumentEvaluationRepositoryImpl

    @Autowired
    lateinit var entityManager: TestEntityManager

    @Autowired
    lateinit var entityManagerFactory: EntityManagerFactory

    @Test
    fun `제출된 평가의 총점 평균만 지원자별로 집계한다`() {
        // 지원자 1: 제출 80점 + 제출 60점 + 임시저장 100점(제외) -> 평균 70
        save(applicantId = 1L, evaluatorUserId = 10L, scores = listOf(50, 30), submitted = true)
        save(applicantId = 1L, evaluatorUserId = 11L, scores = listOf(40, 20), submitted = true)
        save(applicantId = 1L, evaluatorUserId = 12L, scores = listOf(60, 40), submitted = false)
        // 지원자 2: 제출했지만 항목이 없는 평가는 0점으로 센다 -> 평균 0
        save(applicantId = 2L, evaluatorUserId = 10L, scores = emptyList(), submitted = true)
        // 지원자 3: 제출된 평가가 없음 -> 결과에 포함되지 않는다
        save(applicantId = 3L, evaluatorUserId = 10L, scores = listOf(10), submitted = false)
        flushAndClear()

        val averages = repository.findAverageSubmittedTotalScoreByApplicantIds(listOf(1L, 2L, 3L, 4L))

        assertThat(averages).containsEntry(1L, 70.0).containsEntry(2L, 0.0)
        assertThat(averages.keys).containsExactlyInAnyOrder(1L, 2L)
    }

    @Test
    fun `집계 조회는 지원자 수와 무관하게 쿼리 1번이다`() {
        val counter = QueryCounter(entityManagerFactory)
        (1L..50L).forEach { applicantId ->
            (10L..12L).forEach { evaluatorId ->
                save(applicantId, evaluatorId, listOf(7, 3), submitted = true)
            }
        }
        flushAndClear()

        val queries = counter.count {
            repository.findAverageSubmittedTotalScoreByApplicantIds((1L..50L).toList())
        }

        assertThat(queries).isEqualTo(1L)
    }

    @Test
    fun `지원자 목록이 비어 있으면 쿼리 없이 빈 결과를 반환한다`() {
        val counter = QueryCounter(entityManagerFactory)

        val queries = counter.count {
            assertThat(repository.findAverageSubmittedTotalScoreByApplicantIds(emptyList())).isEmpty()
        }

        assertThat(queries).isZero()
    }

    private fun save(applicantId: Long, evaluatorUserId: Long, scores: List<Int>, submitted: Boolean) {
        repository.save(
            DocumentEvaluation(
                applicantId = applicantId,
                evaluatorUserId = evaluatorUserId,
                items = scores.mapIndexed { index, score -> DocumentEvaluationItem(index + 1L, score, "memo") },
                overallComment = "comment",
                result = DocumentResult.PENDING,
                submittedAt = if (submitted) Instant.parse("2025-01-01T00:00:00Z") else null,
            ),
        )
    }

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }
}
