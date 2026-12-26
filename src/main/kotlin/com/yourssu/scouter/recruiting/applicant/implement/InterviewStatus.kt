package com.yourssu.scouter.recruiting.applicant.implement

/** 면접 심사 상태 */
enum class InterviewStatus {

    /** 면접 진행 전 */
    BEFORE,

    /** 평가 대기 */
    WAITING,

    /** 평가 중 */
    IN_PROGRESS,

    /** 합격 */
    PASSED,

    /** 불합격 */
    FAILED,
}
