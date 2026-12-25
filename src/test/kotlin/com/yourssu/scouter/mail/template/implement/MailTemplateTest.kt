package com.yourssu.scouter.mail.template.implement

import com.yourssu.scouter.mail.support.exception.InvalidMailRenderingException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.Instant

@Suppress("NonAsciiCharacters")
class MailTemplateTest {

    private val key = "var-550e8400-e29b-41d4-a716-446655440000"

    @ParameterizedTest
    @CsvSource(
        "DATE, 2027년 03월 06일",
        "TIME, 00:30",
        "DATETIME, 2027년 03월 06일 00:30",
    )
    fun `날짜와 시간 변수는 서울 시간으로 표시된다`(type: VariableType, expected: String) {
        val shared = TemplateVariable.UserInput(key, "일시", type, perRecipient = false)
        val perRecipient = shared.copy(perRecipient = true)
        val bindings = mapOf(key to "2027-03-05T15:30:00.000Z")

        assertThat(render(shared, context(sharedBindings = bindings))).isEqualTo(expected)
        assertThat(render(perRecipient, context(recipientBindings = bindings))).isEqualTo(expected)
    }

    @ParameterizedTest
    @CsvSource(
        "TIME, 14:00",
        "TIME, 2027-03-05T14:00",
        "TIME, ''",
        "DATETIME, 2027-03-05T14:00",
        "DATETIME, 2027-03-05",
        "DATETIME, ''",
    )
    fun `시간 변수의 값이 UTC 일시 형식이 아니면 렌더링할 수 없다`(type: VariableType, value: String) {
        val shared = TemplateVariable.UserInput(key, "일시", type, perRecipient = false)
        val perRecipient = shared.copy(perRecipient = true)
        val bindings = mapOf(key to value)

        assertThatThrownBy { render(shared, context(sharedBindings = bindings)) }
            .isInstanceOf(InvalidMailRenderingException::class.java)
        assertThatThrownBy { render(perRecipient, context(recipientBindings = bindings)) }
            .isInstanceOf(InvalidMailRenderingException::class.java)
    }

    @Test
    fun `날짜 변수의 값이 UTC 일시 형식이 아니면 원본을 그대로 표시한다`() {
        val date = TemplateVariable.UserInput(key, "날짜", VariableType.DATE, perRecipient = false)

        assertThat(render(date, context(sharedBindings = mapOf(key to "3월 5일")))).isEqualTo("3월 5일")
    }

    @Test
    fun `면접 시간 변수는 면접 시작 일시로 채워진다`() {
        val context = context(interviews = listOf(interview))

        assertThat(render(interviewTime, context)).isEqualTo("2027년 03월 05일 14:00")
    }

    @Test
    fun `면접 장소 변수는 면접 장소로 채워진다`() {
        val context = context(interviews = listOf(interview))

        assertThat(render(interviewLocation, context)).isEqualTo("정보과학관 101호")
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 2])
    fun `면접 일정이 1건이 아니면 면접 시간과 면접 장소 변수를 렌더링할 수 없다`(count: Int) {
        val context = context(interviews = List(count) { interview })

        assertThatThrownBy { render(interviewTime, context) }
            .isInstanceOf(InvalidMailRenderingException::class.java)
        assertThatThrownBy { render(interviewLocation, context) }
            .isInstanceOf(InvalidMailRenderingException::class.java)
    }

    @Test
    fun `면접 시간과 면접 장소 변수가 없는 템플릿은 면접 일정이 없어도 렌더링된다`() {
        val text = TemplateVariable.UserInput(key, "내용", VariableType.TEXT, perRecipient = false)

        assertThat(render(text, context(sharedBindings = mapOf(key to "안내")))).isEqualTo("안내")
    }

    private val interviewTime = TemplateVariable.InterviewTime(key, "면접 시간")
    private val interviewLocation = TemplateVariable.InterviewLocation(key, "면접 장소")
    private val interview = RecipientInterview(Instant.parse("2027-03-05T05:00:00Z"), "정보과학관 101호")

    private fun render(variable: TemplateVariable, context: MailRenderContext): String {
        val mail = MailTemplate(
            title = "면접 안내",
            subject = RenderableText("{{$key}}"),
            bodyHtml = "<p>{{$key}}</p>",
            variables = listOf(variable),
            createdBy = 1L,
        ).createMail(context)
        assertThat(mail.mailBody).isEqualTo("<p>${mail.mailSubject}</p>")
        return mail.mailSubject
    }

    private fun context(
        interviews: List<RecipientInterview> = emptyList(),
        sharedBindings: Map<String, String> = emptyMap(),
        recipientBindings: Map<String, String> = emptyMap(),
    ) = MailRenderContext(
        recipientEmail = "applicant@example.com",
        ccEmails = emptyList(),
        bccEmails = emptyList(),
        recipientAttributes = emptyMap(),
        interviews = interviews,
        sharedBindings = sharedBindings,
        recipientBindings = recipientBindings,
    )
}
