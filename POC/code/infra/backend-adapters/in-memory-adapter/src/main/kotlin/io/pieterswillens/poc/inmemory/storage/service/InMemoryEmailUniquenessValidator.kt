package io.pieterswillens.poc.inmemory.storage

import io.pieterswillens.poc.domain.email.EmailRepository
import io.pieterswillens.poc.domain.email.ports.EmailUniquenessValidationResult
import io.pieterswillens.poc.domain.email.ports.EmailUniquenessValidator
import io.pieterswillens.poc.vocabulary.EmailMessageId

class InMemoryEmailUniquenessValidator(private val emailRepository: EmailRepository) : EmailUniquenessValidator {
    override fun validate(messageId: EmailMessageId): EmailUniquenessValidationResult {
        val email = emailRepository
            .list()
            .firstOrNull { it.emailMessageId == messageId }

        return if (email == null) {
            EmailUniquenessValidationResult.BestaatNogNiet
        } else {
            EmailUniquenessValidationResult.BestaatAl(email.emailId)
        }
    }
}