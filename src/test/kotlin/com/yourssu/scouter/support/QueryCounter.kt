package com.yourssu.scouter.support

import jakarta.persistence.EntityManagerFactory
import org.hibernate.SessionFactory

/**
 * Hibernate Statistics로 블록 안에서 실행된 JDBC statement 수를 센다.
 * N+1 회귀 테스트용. 사용하는 테스트는 `hibernate.generate_statistics=true`를 켜야 한다.
 */
class QueryCounter(entityManagerFactory: EntityManagerFactory) {

    private val statistics = entityManagerFactory.unwrap(SessionFactory::class.java).statistics

    init {
        statistics.isStatisticsEnabled = true
    }

    fun count(block: () -> Unit): Long {
        statistics.clear()
        block()
        return statistics.prepareStatementCount
    }
}
