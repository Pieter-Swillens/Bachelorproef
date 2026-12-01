package io.pieterswillens.poc.inmemory.storage.service

import io.pieterswillens.poc.domain.dataset.Dataset
import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.domain.dataset.Sample
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.GeefTrainingsDatasetResponse
import io.pieterswillens.poc.domain.risicomodel.GeefTrainingsDatasetService
import io.pieterswillens.poc.domain.risicomodel.TrainingsData
import io.pieterswillens.poc.inmemory.storage.InMemoryDatasetRepository
import io.pieterswillens.poc.inmemory.storage.repository.InMemoryEmailRepository
import io.pieterswillens.poc.testdoubles.dataset.MockDatasetRepository
import io.pieterswillens.poc.testdoubles.dataset.MockGeefTrainingsDatasetService
import io.pieterswillens.poc.testdoubles.dataset.testbuilder.DatasetTestBuilder
import io.pieterswillens.poc.testdoubles.email.testbuilders.GeregistreerdeEmailTestBuilder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface GeefTrainingsDatasetServiceTest {
    val datasetRepository: DatasetRepository
    val service: GeefTrainingsDatasetService
    fun aDataset(withKenmerkenNogNietBerekendEmail: Boolean = false): Dataset

    @Test
    fun `when a dataset is saved then it is returned as trainingsdata`() {
        datasetRepository.save(aDataset())

        val result = service.geefTrainingsSet()

        assertThat(result).isInstanceOfSatisfying(GeefTrainingsDatasetResponse.Ok::class.java) {
            assertThat(it.trainingsData).hasOnlyElementsOfType(TrainingsData::class.java)
            assertThat(it.trainingsData.first().kenmerkenprofiel.keys).containsExactlyElementsOf(DetectiekenmerkId.entries)
        }
    }

    @Test
    fun `when the dataset does not exist then it results in not found`() {
        val result = service.geefTrainingsSet()

        assertThat(result).isEqualTo(GeefTrainingsDatasetResponse.DatasetNotFound)
    }

    @Test
    fun `when the dataset contains an email of which the detectiekenmerken are not yet berekend`() {
        datasetRepository.save(aDataset(withKenmerkenNogNietBerekendEmail = true))

        val result = service.geefTrainingsSet()

        assertThat(result).isEqualTo(GeefTrainingsDatasetResponse.DetectiekenmerkenNogNietBerekend)
    }

}

@DisplayName("Given an InMemoryGeefTrainingsDatasetService")
class InMemoryGeefTrainingsDatasetServiceTest : GeefTrainingsDatasetServiceTest {
    val emailRepository = InMemoryEmailRepository()
    override val datasetRepository = InMemoryDatasetRepository()
    override val service = InMemoryGeefTrainingsDatasetService(datasetRepository, emailRepository)

    override fun aDataset(withKenmerkenNogNietBerekendEmail: Boolean): Dataset {
        val dataset = DatasetTestBuilder().build()
        dataset.trainingSet.forEach { saveEmail(it) }
        dataset.evaluatieSet.forEach { saveEmail(it) }
        if (withKenmerkenNogNietBerekendEmail) {
            emailRepository.save(
                GeregistreerdeEmailTestBuilder()
                    .with(emailId = dataset.trainingSet.first().emailId)
                    .build()
            )
        }
        return dataset
    }

    private fun saveEmail(sample: Sample) {
        emailRepository.save(
            GeregistreerdeEmailTestBuilder()
                .with(emailId = sample.emailId)
                .detectiekenmerkenBerekend()
                .build()
        )
    }
}

@DisplayName("Given a MockGeefTrainingsDatasetService")
class MockGeefTrainingsDatasetServiceTest : GeefTrainingsDatasetServiceTest {
    override val datasetRepository = MockDatasetRepository()
    override val service = MockGeefTrainingsDatasetService(datasetRepository)

    override fun aDataset(withKenmerkenNogNietBerekendEmail: Boolean): Dataset {
        if (withKenmerkenNogNietBerekendEmail) {
            service.detectiekenmerkenNogNietBerekend = true
        }
        return DatasetTestBuilder().build()
    }
}