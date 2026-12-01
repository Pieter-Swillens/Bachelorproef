package io.pieterswillens.poc.testdoubles.email.testbuilders

import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import io.pieterswillens.poc.vocabulary.RawEmail
import java.util.*

class RawEmailTestBuilder {

    private var bestandsnaam: String = "email.eml"
    private var emailAard: EmailAard = EmailAard.LEGITIEM

    private var messageId = UUID.randomUUID().toString()
    private var fromEmail = EmailAdres.noOps
    private var replyToEmail = EmailAdres.noOps
    private var returnPathEmail = EmailAdres.noOps
    private var displayName = EmailDisplayName.from("Pieter Swillens")

    fun with(
        bestandsnaam: String? = null,
        emailAard: EmailAard? = null,
        fromEmail: EmailAdres? = null,
        replyToEmail: EmailAdres? = null,
        returnPathEmail: EmailAdres? = null,
        displayName: EmailDisplayName? = null,
        messageId: String? = null,
    ): RawEmailTestBuilder {
        bestandsnaam?.let { this.bestandsnaam = it }
        emailAard?.let { this.emailAard = it }
        fromEmail?.let { this.fromEmail = it }
        replyToEmail?.let { this.replyToEmail = it }
        returnPathEmail?.let { this.returnPathEmail = it }
        displayName?.let { this.displayName = it }
        messageId?.let { this.messageId = it }

        return this
    }

    fun build(): RawEmail =
        RawEmail(
            bestandsnaam = bestandsnaam,
            emailAard = emailAard,
            content = EMAIL_TEMPLATE
                .replace(FROM_EMAIL_PLACEHOLDER, fromEmail.value)
                .replace(DISPLAY_NAME_PLACEHOLDER, displayName.value)
                .replace(REPLY_TO_EMAIL_PLACEHOLDER, replyToEmail.value)
                .replace(RETURN_PATH_EMAIL_PLACEHOLDER, returnPathEmail.value)
                .replace(MESSAGE_ID_PLACEHOLDER, messageId)
                .trimIndent()
                .toByteArray()
        )

    fun buildEmpty(): RawEmail =
        RawEmail(
            bestandsnaam = bestandsnaam,
            emailAard = emailAard,
            content = EMPTY_EMAIL_TEMPLATE
                .replace(FROM_EMAIL_PLACEHOLDER, fromEmail.value)
                .replace(MESSAGE_ID_PLACEHOLDER, messageId)
                .trimIndent()
                .toByteArray()
        )

    companion object {
        private const val FROM_EMAIL_PLACEHOLDER = "{FROM_EMAIL}"
        private const val DISPLAY_NAME_PLACEHOLDER = "{DISPLAY_NAME_PLACEHOLDER}"
        private const val REPLY_TO_EMAIL_PLACEHOLDER = "{REPLY_TO_EMAIL}"
        private const val RETURN_PATH_EMAIL_PLACEHOLDER = "{RETURN_PATH_EMAIL}"
        private const val MESSAGE_ID_PLACEHOLDER = "{MESSAGE_ID}"

        private const val EMAIL_TEMPLATE = """
            From: $DISPLAY_NAME_PLACEHOLDER <$FROM_EMAIL_PLACEHOLDER>
            Reply-To: $REPLY_TO_EMAIL_PLACEHOLDER
            Return-Path: $RETURN_PATH_EMAIL_PLACEHOLDER
            Message-Id: $MESSAGE_ID_PLACEHOLDER
            
            Dit is een test builder email
        """

        private const val EMPTY_EMAIL_TEMPLATE = """
            From: $FROM_EMAIL_PLACEHOLDER
            Message-Id: $MESSAGE_ID_PLACEHOLDER
            
            Dit is een test builder email
        """
    }

}