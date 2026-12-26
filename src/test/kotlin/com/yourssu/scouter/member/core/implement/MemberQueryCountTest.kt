package com.yourssu.scouter.member.core.implement

import com.yourssu.scouter.common.configuration.JpaConfiguration
import com.yourssu.scouter.masterdata.department.storage.DepartmentEntity
import com.yourssu.scouter.masterdata.division.storage.DivisionEntity
import com.yourssu.scouter.masterdata.part.storage.PartEntity
import com.yourssu.scouter.member.core.storage.ActiveMemberEntity
import com.yourssu.scouter.member.core.storage.ActiveMemberRepositoryImpl
import com.yourssu.scouter.member.core.storage.CompletedMemberRepositoryImpl
import com.yourssu.scouter.member.core.storage.GraduatedMemberRepositoryImpl
import com.yourssu.scouter.member.core.storage.InactiveMemberRepositoryImpl
import com.yourssu.scouter.member.core.storage.MemberEntity
import com.yourssu.scouter.member.core.storage.MemberPartEntity
import com.yourssu.scouter.member.core.storage.MemberRepositoryImpl
import com.yourssu.scouter.member.core.storage.WithdrawnMemberRepositoryImpl
import com.yourssu.scouter.support.QueryCounter
import jakarta.persistence.EntityManagerFactory
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager
import org.springframework.context.annotation.Import
import java.time.Instant
import java.time.LocalDate

/**
 * 멤버 조회의 N+1 회귀 방지 테스트.
 * 핵심은 "쿼리 수가 데이터 건수에 비례해 늘어나지 않는다"는 것이다.
 */
@DataJpaTest(properties = ["spring.jpa.properties.hibernate.generate_statistics=true"])
@Import(
    JpaConfiguration::class,
    MemberReader::class,
    MemberEvaluatorDirectory::class,
    MemberRepositoryImpl::class,
    ActiveMemberRepositoryImpl::class,
    InactiveMemberRepositoryImpl::class,
    CompletedMemberRepositoryImpl::class,
    GraduatedMemberRepositoryImpl::class,
    WithdrawnMemberRepositoryImpl::class,
)
@Suppress("NonAsciiCharacters")
class MemberQueryCountTest {

    @Autowired
    lateinit var memberReader: MemberReader

    @Autowired
    lateinit var evaluatorDirectory: MemberEvaluatorDirectory

    @Autowired
    lateinit var entityManager: TestEntityManager

    @Autowired
    lateinit var entityManagerFactory: EntityManagerFactory

    private lateinit var queryCounter: QueryCounter
    private lateinit var department: DepartmentEntity
    private lateinit var parts: List<PartEntity>
    private var seeded = 0

    @BeforeEach
    fun setUp() {
        queryCounter = QueryCounter(entityManagerFactory)
        department = entityManager.persist(DepartmentEntity(collegeId = 1L, name = "컴퓨터학부"))
        val division = entityManager.persist(DivisionEntity(null, "개발", 1))
        parts = listOf("Backend", "Frontend").mapIndexed { index, name ->
            entityManager.persist(PartEntity(null, division, name, index + 1))
        }
    }

    @Test
    fun `활동 멤버 목록 조회의 쿼리 수는 멤버 수와 무관하다`() {
        seedActiveMembers(3)
        val withFew = queryCounter.count { memberReader.readAllActive() }

        seedActiveMembers(30)
        val withMany = queryCounter.count { memberReader.readAllActive() }

        // 멤버가 10배로 늘어도 쿼리 수가 늘어나면 안 된다 (N+1이면 withMany가 30 이상이 된다).
        assertThat(withMany).isLessThanOrEqualTo(withFew)
        assertThat(withMany).isLessThanOrEqualTo(MAX_QUERIES_FOR_LIST)
    }

    @Test
    fun `활동 멤버 목록은 파트까지 모두 채워서 반환한다`() {
        seedActiveMembers(5)

        val members = memberReader.readAllActive()

        assertThat(members).hasSize(5)
        assertThat(members).allSatisfy { assertThat(it.member.parts).hasSize(1) }
    }

    @Test
    fun `평가자 정보를 여러 명 조회해도 쿼리 수가 늘지 않는다`() {
        val emails = seedActiveMembers(20)

        val forOne = queryCounter.count { evaluatorDirectory.findEvaluatorInfos(emails.take(1)) }
        val forAll = queryCounter.count { evaluatorDirectory.findEvaluatorInfos(emails) }

        assertThat(forAll).isLessThanOrEqualTo(forOne)
        assertThat(forAll).isLessThanOrEqualTo(MAX_QUERIES_FOR_LIST)
    }

    @Test
    fun `평가자 정보 배치 조회는 활동 멤버만 이메일로 매핑해 반환한다`() {
        val emails = seedActiveMembers(3)

        val infos = evaluatorDirectory.findEvaluatorInfos(emails + "unknown@example.com")

        assertThat(infos.keys).containsExactlyInAnyOrderElementsOf(emails)
        assertThat(infos.getValue(emails.first()).partName).isNotBlank()
    }

    /** 활동 멤버를 [count]명 추가하고 이메일 목록을 반환한다. 이후 영속성 컨텍스트를 비워 1차 캐시 영향을 없앤다. */
    private fun seedActiveMembers(count: Int): List<String> {
        val emails = (1..count).map { index ->
            val number = ++seeded
            val member = entityManager.persist(
                MemberEntity(
                    name = "멤버$number",
                    email = "member$number@example.com",
                    phoneNumber = "010-0000-%04d".format(number),
                    birthDate = LocalDate.of(2000, 1, 1),
                    department = department,
                    studentId = "2024%04d".format(number),
                    role = MemberRole.MEMBER,
                    nicknameEnglish = "nick$number",
                    nicknameKorean = "닉$number",
                    state = MemberState.ACTIVE,
                    joinDate = LocalDate.of(2024, 3, 1),
                    note = "",
                    stateUpdatedTime = Instant.parse("2024-03-01T00:00:00Z"),
                ),
            )
            entityManager.persist(ActiveMemberEntity(member = member))
            entityManager.persist(MemberPartEntity(member = member, part = parts[index % parts.size]))
            member.email
        }
        entityManager.flush()
        entityManager.clear()

        return emails
    }

    companion object {
        /** active_member(+member+department 조인) 1회 + member_part 일괄 조회 1회 + 여유. */
        private const val MAX_QUERIES_FOR_LIST = 4L
    }
}
