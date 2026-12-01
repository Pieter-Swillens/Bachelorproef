package io.pieterswillens.poc.inmemory.storage

import io.pieterswillens.poc.domain.dataset.Sample
import io.pieterswillens.poc.domain.dataset.SampleRepository
import io.pieterswillens.poc.inmemory.storage.repository.InMemorySampleRepository
import io.pieterswillens.poc.testdoubles.dataset.MockSampleRepository
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface SampleRepositoryTest {
    val repository: SampleRepository

    @Test
    fun `when saving a sample then it should be saved`() {
        repository.save(aSample)

        assertThat(repository.get(emailId)).isEqualTo(aSample)
    }

    @Test
    fun `when trying to get a non existing email then nothing should be returned`() {
        val nonExistingEmailId = EmailId.createNew()

        repository.save(aSample)

        assertThat(repository.get(nonExistingEmailId)).isNull()
    }

    private companion object {
        private val emailId = EmailId.createNew()

        private val aSample = Sample(
            emailId = emailId,
            bestandsnaam = "irrelevant",
            aard = EmailAard.PHISHING
        )
    }
}

@DisplayName("Given an InMemorySampleRepository")
class InMemorySampleRepositoryTest: SampleRepositoryTest {
    override val repository = InMemorySampleRepository()
}

@DisplayName("Given a MockSampleRepository")
class MockSampleRepositoryTest: SampleRepositoryTest {
    override val repository = MockSampleRepository()
}