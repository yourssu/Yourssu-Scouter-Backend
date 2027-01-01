package com.yourssu.scouter.recruiting.applicant.implement

/** 지원자 목록 조회 조건. null 은 조건을 걸지 않는다는 뜻이고, 빈 집합은 해당하는 지원자가 없다는 뜻이다. */
data class ApplicantSearchCondition(
    val name: String?,
    val states: Set<ApplicantState>?,
    val semesterIds: Set<Long>?,
    val partIds: Set<Long>?,
)
