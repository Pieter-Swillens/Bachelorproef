package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.vocabulary.EmailMessageId

object MessageIdIsOngeldigOpgebouwd : Detectiekenmerk {
    override val id = DetectiekenmerkId.B2_MESSAGE_ID_IS_ONGELDIG_OPGEBOUWD

    override fun evaluate(email: Email): ExtractieResult {
        return if (email.emailMessageId.isGeldigOpgebouwd()) {
            ExtractieResult.NietAfwijkend
        } else {
            ExtractieResult.Afwijkend(
                "De Message-ID (${email.emailMessageId.value}) is ongeldig opgebouwd."
            )
        }
    }

    private fun EmailMessageId.isGeldigOpgebouwd(): Boolean {
        return MESSAGE_ID_REGEX.matches(value)
    }

    private val MESSAGE_ID_REGEX = Regex(
        """^<[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@(?:[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*|\[[!-Z^-~]*])>$"""
    )
}