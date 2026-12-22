ALTER TABLE applicant
    ADD COLUMN interview_completed_at DATETIME(6) NULL;

-- 이 기능 이전에 면접 평가가 제출된 지원자는 면접이 끝난 것으로 채운다
UPDATE applicant a
    INNER JOIN (
        SELECT applicant_id, MIN(submitted_at) AS completed_at
        FROM final_evaluation
        WHERE submitted_at IS NOT NULL
        GROUP BY applicant_id
    ) f ON f.applicant_id = a.id
SET a.interview_completed_at = f.completed_at;
