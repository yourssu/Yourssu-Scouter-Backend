package com.yourssu.scouter.mail.template.application

import com.yourssu.scouter.mail.core.implement.MailAttachmentReference
import com.yourssu.scouter.mail.template.implement.MailTemplate
import com.yourssu.scouter.mail.template.implement.RenderableText
import com.yourssu.scouter.mail.template.implement.TemplateVariable
import com.yourssu.scouter.mail.template.implement.VariableType
import com.yourssu.scouter.mail.support.exception.InvalidTemplateException
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class CreateMailTemplateRequest(
    @field:NotBlank
    @field:Schema(description = "메일 템플릿 제목", example = "합격 안내 메일")
    val title: String,
    @field:NotBlank
    @field:Schema(
        description = "메일 제목. 변수는 {{var-{UUID}}} 형식으로 사용",
        example = "[유어슈] {{var-550e8400-e29b-41d4-a716-446655440000}}님 면접 안내",
    )
    val subject: String,
    @field:NotBlank
    @field:Size(max = 100_000, message = "메일 템플릿 본문은 최대 100000자까지 입력 가능합니다")
    @field:Schema(
        description = "메일 본문 HTML. 변수는 {{var-{UUID}}} 형식으로 사용",
        example = "<p>안녕하세요 {{var-550e8400-e29b-41d4-a716-446655440000}}님</p>",
    )
    val bodyHtml: String,
    @field:NotNull
    @field:Schema(description = "템플릿 변수 목록")
    val variables: List<TemplateVariableRequest> = emptyList(),
    @field:Schema(description = "첨부파일 참조 목록")
    val attachmentReferences: List<AttachmentReferenceRequest> = emptyList(),
) {
    @Schema(description = "템플릿 변수 정보")
    data class TemplateVariableRequest(
        @field:Schema(
            description = "변수 키. var-{UUID} 형식이어야 함 (예: var-550e8400-e29b-41d4-a716-446655440000)",
            example = "var-550e8400-e29b-41d4-a716-446655440000",
            pattern = "^var-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
        )
        val key: String,
        @field:Schema(
            description = "변수 타입. PERSON, DATE, TIME, DATETIME, LINK, TEXT는 사용자 입력 변수. APPLICANT, PARTNAME, INTERVIEW_TIME, INTERVIEW_LOCATION은 자동 채움 변수",
            example = "TEXT",
            allowableValues = ["PERSON", "DATE", "TIME", "DATETIME", "LINK", "TEXT", "APPLICANT", "PARTNAME", "INTERVIEW_TIME", "INTERVIEW_LOCATION"],
        )
        val type: VariableType,
        @field:Schema(description = "변수 표시 이름", example = "면접 일시")
        val displayName: String,
        @field:Schema(description = "수신자별로 다른 값 입력 여부. USER_INPUT 타입에만 적용", example = "true")
        val perRecipient: Boolean,
        @field:Schema(
            description = "APPLICANT 타입 변수의 속성 키. RecipientAttributeResolver.availableKeys() 에서 제공하는 값이어야 함",
            example = "applicant.name",
            nullable = true,
        )
        val attributeKey: String? = null,
    )

    @Schema(description = "첨부파일 참조 정보")
    data class AttachmentReferenceRequest(
        @field:Schema(description = "업로드된 파일 ID", example = "11")
        val fileId: Long,
    )

    fun toDomain(createdBy: Long): MailTemplate {
        return MailTemplate(
            title = title,
            subject = RenderableText(subject),
            bodyHtml = bodyHtml,
            variables = variables.map { v ->
                when {
                    v.type.isUserInputType() ->
                        TemplateVariable.UserInput(v.key, v.displayName, v.type, v.perRecipient)
                    v.type == VariableType.APPLICANT ->
                        TemplateVariable.ApplicantBound(
                            v.key, v.displayName,
                            requireNotNull(v.attributeKey) {
                                "APPLICANT 타입 변수는 attributeKey가 필요합니다: ${v.key}"
                            },
                        )
                    v.type == VariableType.PARTNAME ->
                        TemplateVariable.PartName(v.key, v.displayName)
                    v.type == VariableType.INTERVIEW_TIME ->
                        TemplateVariable.InterviewTime(v.key, v.displayName)
                    v.type == VariableType.INTERVIEW_LOCATION ->
                        TemplateVariable.InterviewLocation(v.key, v.displayName)
                    else -> throw InvalidTemplateException("지원하지 않는 변수 타입: ${v.type}")
                }
            },
            attachmentReferences = attachmentReferences.map {
                MailAttachmentReference(fileId = it.fileId, fileName = "", contentType = "", storageKey = "")
            },
            createdBy = createdBy,
        )
    }
}
