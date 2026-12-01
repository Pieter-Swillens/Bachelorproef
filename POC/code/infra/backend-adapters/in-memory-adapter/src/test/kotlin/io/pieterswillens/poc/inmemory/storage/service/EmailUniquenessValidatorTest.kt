package io.pieterswillens.poc.inmemory.storage

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.EmailRepository
import io.pieterswillens.poc.domain.email.ports.EmailUniquenessValidationResult
import io.pieterswillens.poc.domain.email.ports.EmailUniquenessValidator
import io.pieterswillens.poc.testdoubles.email.MockEmailRepository
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailId
import io.pieterswillens.poc.vocabulary.EmailMessageId
import org.assertj.core.api.AssertionsForClassTypes.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface EmailUniquenessValidatorTest {
    val emailRepository: EmailRepository
    val service: EmailUniquenessValidator

    @BeforeEach
    fun setUp() {
        emailRepository.save(anEmail)
    }

    @Test
    fun `when validating a messageId of an email of a non registered email`() {
        val result = service.validate(EmailMessageId.random())

        assertThat(result).isEqualTo(EmailUniquenessValidationResult.BestaatNogNiet)
    }

    @Test
    fun `when validating a messageId of an alreay registered email`() {
        val result = service.validate(anEmail.emailMessageId)

        assertThat(result).isInstanceOfSatisfying(EmailUniquenessValidationResult.BestaatAl::class.java) {
            assertThat(it.emailId).isEqualTo(anEmail.emailId)
        }
    }

    private companion object {
        private val emailId = EmailId.createNew()
        private val emailMessageId = EmailMessageId.random()

        private val anEmail = Email.fromSnapshot(
            EmailSnapshotTestBuilder()
                .with(
                    emailId = emailId,
                    emailMessageId = emailMessageId
                )
                .build()
        )
    }
}

@DisplayName("Given an InMemoryEmailUniquenessValidator")
class InMemoryEmailUniquenessValidatorTest : EmailUniquenessValidatorTest {
    override val emailRepository = MockEmailRepository()
    override val service = InMemoryEmailUniquenessValidator(emailRepository)
}

@DisplayName("Given a MockEmailUniquenessValidator")
class MockEmailUniquenessValidatorTest : EmailUniquenessValidatorTest {
    val repository = MockEmailRepository()

    override val emailRepository = repository
    override val service = repository
}