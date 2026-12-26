package com.yourssu.scouter.recruiting.applicant.implement

/** 과제 심사 상태. 과제 공지/제출 여부는 저장하지 않아 합불 전까지는 PENDING 하나로 본다. */
enum class AssignmentStatus {

    /** 결과 대기 */
    PENDING,

    /** 합격 */
    PASSED,

    /** 불합격 */
    FAILED,
}
