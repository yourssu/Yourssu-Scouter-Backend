package com.yourssu.scouter.mail.core.business

import com.yourssu.scouter.mail.template.implement.RecipientInterview

interface MailRecipientLookup {
    fun findByIds(applicantIds: List<Long>): Map<Long, MailRecipientProfile>
}

data class MailRecipientProfile(
    val email: String,
    val attributes: Map<String, String>,
    val interviews: List<RecipientInterview>,
)
