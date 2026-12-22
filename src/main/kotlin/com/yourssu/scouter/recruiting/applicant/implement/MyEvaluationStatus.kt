package com.yourssu.scouter.recruiting.applicant.implement

/** 조회하는 사용자 본인의 평가 제출 여부 */
enum class MyEvaluationStatus {

    /** 제출 완료 */
    SUBMITTED,

    /** 미완료 */
    NOT_SUBMITTED,
;

    companion object {
        fun of(submitted: Boolean): MyEvaluationStatus = if (submitted) SUBMITTED else NOT_SUBMITTED
    }
}
