package com.yourssu.scouter.mail.core.business

import java.time.Instant

interface MailRecipientLookup {
    fun findByIds(applicantIds: List<Long>): Map<Long, MailRecipientProfile>
}

data class MailRecipientProfile(
    val email: String,
    val attributes: Map<String, String>,
    val interviewStartTimes: List<Instant>,
)
