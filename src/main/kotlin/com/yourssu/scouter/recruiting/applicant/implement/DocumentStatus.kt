package com.yourssu.scouter.recruiting.applicant.implement

/** 서류 심사 상태 */
enum class DocumentStatus {

    /** 평가 대기 */
    WAITING,

    /** 평가 중 */
    IN_PROGRESS,

    /** 합격 */
    PASSED,

    /** 불합격 */
    FAILED,
}
