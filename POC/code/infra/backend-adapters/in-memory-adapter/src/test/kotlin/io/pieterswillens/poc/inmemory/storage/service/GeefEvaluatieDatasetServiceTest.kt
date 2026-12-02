package io.pieterswillens.poc.inmemory.storage.service

import io.pieterswillens.poc.domain.dataset.Dataset
import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.domain.dataset.Sample
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.EvaluatieData
import io.pieterswillens.poc.domain.risicomodel.GeefEvaluatieDatasetResponse
import io.pieterswillens.poc.domain.risicomodel.GeefEvaluatieDatasetService
import io.pieterswillens.poc.inmemory.storage.InMemoryDatasetRepository
import io.pieterswillens.poc.inmemory.storage.repository.InMemoryEmailRepository
import io.pieterswillens.poc.testdoubles.dataset.MockDatasetRepository
import io.pieterswillens.poc.testdoubles.dataset.MockGeefEvaluatieDatasetService
import io.pieterswillens.poc.testdoubles.dataset.testbuilder.DatasetTestBuilder
import io.pieterswillens.poc.testdoubles.email.testbuilders.GeregistreerdeEmailTestBuilder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface GeefEvaluatieDatasetServiceTest {
    val datasetRepository: DatasetRepository
    val service: GeefEvaluatieDatasetService
    fun aDataset(withKenmerkenNogNietBerekendEmail: Boolean = false): Dataset

    @Test
    fun `when a dataset is saved then its evaluatieset is returned as evaluatiedata`() {
        val dataset = aDataset()
        datasetRepository.save(dataset)

        val result = service.geefEvaluatieSet()

        assertThat(result).isInstanceOfSatisfying(GeefEvaluatieDatasetResponse.Ok::class.java) {
            assertThat(it.evaluatieData).hasOnlyElementsOfType(EvaluatieData::class.java)
            assertThat(it.evaluatieData.map { data -> data.emailId }).containsExactlyInAnyOrderElementsOf(dataset.evaluatieSet.map { sample -> sample.emailId })
            assertThat(it.evaluatieData.first().kenmerkenprofiel.keys).containsExactlyElementsOf(DetectiekenmerkId.entries)
        }
    }

    @Test
    fun `when the dataset does not exist then it results in not found`() {
        val result = service.geefEvaluatieSet()

        assertThat(result).isEqualTo(GeefEvaluatieDatasetResponse.DatasetNotFound)
    }

    @Test
    fun `when the evaluatieset contains an email of which the detectiekenmerken are not yet berekend`() {
        datasetRepository.save(aDataset(withKenmerkenNogNietBerekendEmail = true))

        val result = service.geefEvaluatieSet()

        assertThat(result).isEqualTo(GeefEvaluatieDatasetResponse.DetectiekenmerkenNogNietBerekend)
    }
}

@DisplayName("Given an InMemoryGeefEvaluatieDatasetService")
class InMemoryGeefEvaluatieDatasetServiceTest : GeefEvaluatieDatasetServiceTest {
    val emailRepository = InMemoryEmailRepository()
    override val datasetRepository = InMemoryDatasetRepository()
    override val service = InMemoryGeefEvaluatieDatasetService(datasetRepository, emailRepository)

    override fun aDataset(withKenmerkenNogNietBerekendEmail: Boolean): Dataset {
        val dataset = DatasetTestBuilder().build()
        dataset.trainingSet.forEach { saveEmail(it) }
        dataset.evaluatieSet.forEach { saveEmail(it) }
        if (withKenmerkenNogNietBerekendEmail) {
            emailRepository.save(
                GeregistreerdeEmailTestBuilder()
                    .with(emailId = dataset.evaluatieSet.first().emailId)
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

@DisplayName("Given a MockGeefEvaluatieDatasetService")
class MockGeefEvaluatieDatasetServiceTest : GeefEvaluatieDatasetServiceTest {
    override val datasetRepository = MockDatasetRepository()
    override val service = MockGeefEvaluatieDatasetService(datasetRepository)

    override fun aDataset(withKenmerkenNogNietBerekendEmail: Boolean): Dataset {
        if (withKenmerkenNogNietBerekendEmail) {
            service.detectiekenmerkenNogNietBerekend = true
        }
        return DatasetTestBuilder().build()
    }
}
