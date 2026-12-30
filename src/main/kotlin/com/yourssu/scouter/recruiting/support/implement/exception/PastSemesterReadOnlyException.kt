package com.yourssu.scouter.recruiting.support.implement.exception

import com.yourssu.scouter.common.exception.CustomException
import org.springframework.http.HttpStatus

class PastSemesterReadOnlyException(
    message: String,
) : CustomException(message, "Applicant-004", HttpStatus.CONFLICT)
