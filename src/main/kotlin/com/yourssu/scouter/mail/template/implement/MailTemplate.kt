package com.yourssu.scouter.mail.template.implement
import com.yourssu.scouter.mail.support.utils.MailPlaceholderParser

import com.yourssu.scouter.mail.core.business.MailBodyFormat
import com.yourssu.scouter.mail.core.implement.Mail
import com.yourssu.scouter.mail.core.implement.MailAttachmentReference
import com.yourssu.scouter.mail.support.exception.InvalidMailRenderingException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

class MailTemplate(
    val id: Long? = null,
    val title: String,
    val subject: RenderableText,
    val bodyHtml: String,
    val variables: List<TemplateVariable> = emptyList(),
    val attachmentReferences: List<MailAttachmentReference> = emptyList(),
    val createdBy: Long,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null,
) {
    fun createMail(mailRenderingContext: MailRenderContext): Mail {
        MailRenderer.validate(this, mailRenderingContext)
        val renderedMail = MailRenderer.render(this, mailRenderingContext)

        return Mail(
            receiverEmailAddress = mailRenderingContext.recipientEmail,
            ccEmailAddresses = mailRenderingContext.ccEmails,
            bccEmailAddresses = mailRenderingContext.bccEmails,
            mailSubject = renderedMail.subject,
            mailBody = renderedMail.bodyHtml,
            bodyFormat = MailBodyFormat.HTML,
            attachmentReferences = attachmentReferences,
        )
    }

    fun createMailList(mailRenderingContextList: List<MailRenderContext>): List<Mail> {
        return mailRenderingContextList.map(::createMail)
    }

    fun validateAttachmentReferences() {
        attachmentReferences.forEach { ref ->
            require(ref.storageKey.isNotBlank()) { "첨부파일 storageKey는 비어 있을 수 없습니다." }
            require(ref.fileName.isNotBlank()) { "첨부파일 fileName은 비어 있을 수 없습니다." }
            require(ref.contentType.isNotBlank()) { "첨부파일 contentType은 비어 있을 수 없습니다." }
        }
    }
}

private object MailRenderer {
    fun validate(template: MailTemplate, context: MailRenderContext) {
        template.variables.forEach { variable ->
            val recipientValue = context.recipientBindings[variable.key]
            val sharedValue = context.sharedBindings[variable.key]
            val isError = when (variable) {
                is TemplateVariable.UserInput if variable.perRecipient -> recipientValue == null
                is TemplateVariable.UserInput -> sharedValue == null
                else -> recipientValue != null || sharedValue != null
            }
            if (isError) throw InvalidMailRenderingException()
            if (variable is TemplateVariable.InterviewTime || variable is TemplateVariable.InterviewLocation) {
                validateSingleInterview(context)
            }
        }
    }

    private fun validateSingleInterview(context: MailRenderContext) {
        val count = context.interviews.size
        if (count != 1) {
            throw InvalidMailRenderingException(
                "면접 시간이나 면접 장소 변수를 사용하려면 수신자의 면접 일정이 1건이어야 합니다: ${context.recipientEmail} (현재 ${count}건)",
            )
        }
    }

    private val dateFormat = seoulFormat("yyyy년 MM월 dd일")
    private val timeFormat = seoulFormat("HH:mm")
    private val dateTimeFormat = seoulFormat("yyyy년 MM월 dd일 HH:mm")

    private fun seoulFormat(pattern: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(pattern).withZone(ZoneId.of("Asia/Seoul"))

    fun render(template: MailTemplate, context: MailRenderContext): RenderedMail {
        val values = template.variables.associate { variable ->
            val value = when (variable) {
                is TemplateVariable.UserInput -> {
                    val bindings = if (variable.perRecipient) context.recipientBindings else context.sharedBindings
                    bindings[variable.key]?.let { formatUserInput(variable, it) }
                }
                is TemplateVariable.PartName -> context.recipientAttributes["applicant.part.name"]
                is TemplateVariable.ApplicantBound -> context.recipientAttributes[variable.attributeKey]
                is TemplateVariable.InterviewTime -> dateTimeFormat.format(context.interviews.single().startTime)
                is TemplateVariable.InterviewLocation -> context.interviews.single().location
            } ?: error("Unresolved variable ${variable.key} for recipient ${context.recipientEmail}")
            variable.key to value
        }
        val renderedSubject = template.subject.substitute(values)
        val renderedBody = MailPlaceholderParser.substitute(template.bodyHtml, values)

        return RenderedMail(
            recipientEmail = context.recipientEmail,
            subject = renderedSubject,
            bodyHtml = renderedBody,
        )
    }

    private fun formatUserInput(
        variable: TemplateVariable.UserInput,
        raw: String,
    ): String =
        when (variable.type) {
            // 기존 호출자가 표시용 문자열을 그대로 보낼 수 있어 DATE만 원본을 허용한다
            VariableType.DATE -> dateFormat.formatOrNull(raw) ?: raw
            VariableType.TIME -> timeFormat.formatOrNull(raw) ?: throw invalidTimeInput(variable, raw)
            VariableType.DATETIME -> dateTimeFormat.formatOrNull(raw) ?: throw invalidTimeInput(variable, raw)
            else -> raw
        }

    private fun DateTimeFormatter.formatOrNull(raw: String): String? =
        try {
            format(Instant.parse(raw))
        } catch (e: DateTimeParseException) {
            null
        }

    private fun invalidTimeInput(
        variable: TemplateVariable.UserInput,
        raw: String,
    ) = InvalidMailRenderingException(
        "${variable.type} 변수의 값은 ISO 8601 UTC 문자열이어야 합니다: ${variable.displayName} (입력값: $raw)",
    )

    data class RenderedMail(
        val recipientEmail: String,
        val subject: String,
        val bodyHtml: String,
    )
}
