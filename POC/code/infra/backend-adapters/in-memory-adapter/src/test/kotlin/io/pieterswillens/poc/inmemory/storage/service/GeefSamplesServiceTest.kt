package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.dataset.GeefSamplesService
import io.pieterswillens.poc.domain.dataset.Sample
import io.pieterswillens.poc.domain.dataset.SampleRepository
import io.pieterswillens.poc.testdoubles.dataset.MockSampleRepository
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface GeefSamplesServiceTest {
    val repository: SampleRepository
    val service: GeefSamplesService

    @BeforeEach
    fun setUp() {
        repository.save(sample1)
        repository.save(sample2)
        repository.save(sample3)
    }

    @Test
    fun `when requesting the samples then all saved samples should be returned`() {
        val result = service.geefSamples()

        assertThat(result).hasSize(3)
        assertThat(result).containsExactlyInAnyOrderElementsOf(listOf(sample1, sample2, sample3))
    }

    private companion object {
        val sample1 = Sample(EmailId.createNew(), "irrelevant", EmailAard.PHISHING)
        val sample2 = Sample(EmailId.createNew(), "irrelevant", EmailAard.PHISHING)
        val sample3 = Sample(EmailId.createNew(), "irrelevant", EmailAard.PHISHING)
    }
}

@DisplayName("Given an InMemorySampleRepository")
class InMemoryGeefSamplesServiceTest: GeefSamplesServiceTest {
    override val repository = MockSampleRepository()
    override val service = InMemoryGeefSamplesService(repository)
}

@DisplayName("Given a MockSampleRepository")
class MockGeefSamplesServiceTest: GeefSamplesServiceTest {
    val sampleRepository = MockSampleRepository()

    override val repository = sampleRepository
    override val service = sampleRepository
}