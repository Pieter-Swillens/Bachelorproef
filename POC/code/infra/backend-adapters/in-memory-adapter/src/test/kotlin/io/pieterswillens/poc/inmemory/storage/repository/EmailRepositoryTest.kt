package io.pieterswillens.poc.inmemory.storage

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.EmailRepository
import io.pieterswillens.poc.inmemory.storage.repository.InMemoryEmailRepository
import io.pieterswillens.poc.testdoubles.email.MockEmailRepository
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface EmailRepositoryTest {
    val repository: EmailRepository

    @Test
    fun `when saving an email aggregate then it should be saved`() {
        repository.save(anEmail)

        assertThat(repository.get(emailId)).isEqualTo(anEmail)
    }

    @Test
    fun `when trying to get a non existing email then nothing should be returned`() {
        val nonExistingEmailId = EmailId.createNew()

        repository.save(anEmail)

        assertThat(repository.get(nonExistingEmailId)).isNull()
    }

    private companion object {
        private val emailId = EmailId.createNew()

        private val anEmail = Email.fromSnapshot(
            EmailSnapshotTestBuilder()
                .with(emailId = emailId)
                .build()
        )
    }
}

@DisplayName("Given an InMemoryEmailRepository")
class InMemoryEmailRepositoryTest: EmailRepositoryTest {
    override val repository = InMemoryEmailRepository()
}

@DisplayName("Given a MockEmailRepository")
class MockEmailRepositoryTest: EmailRepositoryTest {
    override val repository = MockEmailRepository()
}