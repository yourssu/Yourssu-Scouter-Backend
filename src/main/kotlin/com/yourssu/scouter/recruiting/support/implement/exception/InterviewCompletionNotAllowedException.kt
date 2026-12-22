package com.yourssu.scouter.recruiting.support.implement.exception

import com.yourssu.scouter.common.exception.CustomException
import org.springframework.http.HttpStatus

class InterviewCompletionNotAllowedException(
    message: String,
) : CustomException(message, "Interview-Completion-001", HttpStatus.BAD_REQUEST)
