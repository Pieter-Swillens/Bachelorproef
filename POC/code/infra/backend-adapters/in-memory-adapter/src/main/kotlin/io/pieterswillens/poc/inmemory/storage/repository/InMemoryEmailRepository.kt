package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.EmailRepository
import io.pieterswillens.poc.vocabulary.EmailId

class InMemoryEmailRepository: EmailRepository {
    private val emails: MutableMap<EmailId, Email> = mutableMapOf()

    override fun save(aggregate: Email) {
        this.emails[aggregate.emailId] = aggregate
    }

    override fun get(id: EmailId) = this.emails[id]
    override fun list() = emails.values.toList()
}