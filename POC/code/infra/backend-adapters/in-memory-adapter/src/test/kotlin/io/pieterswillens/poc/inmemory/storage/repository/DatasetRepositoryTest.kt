package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.inmemory.storage.InMemoryDatasetRepository
import io.pieterswillens.poc.testdoubles.dataset.MockDatasetRepository
import io.pieterswillens.poc.testdoubles.dataset.testbuilder.DatasetTestBuilder
import io.pieterswillens.poc.vocabulary.dataset.DatasetId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface DatasetRepositoryTest {
    val repository: DatasetRepository

    @Test
    fun `when saving a dataset then it should be saved`() {
        repository.save(aDataset)

        assertThat(repository.get(datasetId)).isEqualTo(aDataset)
    }

    @Test
    fun `when trying to get a non existing email then nothing should be returned`() {
        val nonExistingDatasetId = DatasetId.createNew()

        repository.save(aDataset)

        assertThat(repository.get(nonExistingDatasetId)).isNull()
    }

    @Test
    fun `when multiple datasets are stored then only the latest should be returned when requesting the latest dataset`() {
        repository.save(aDataset)
        repository.save(anotherDataset)
        repository.save(latestDataset)

        assertThat(repository.getLatest()).isEqualTo(latestDataset)
    }

    private companion object {
        private val datasetId = DatasetId.createNew()
        private val anotherDatasetId = DatasetId.createNew()
        private val latestDatasetId = DatasetId.createNew()

        private val aDataset = DatasetTestBuilder()
            .with(datasetId = datasetId)
            .build()
        private val anotherDataset = DatasetTestBuilder()
            .with(datasetId = anotherDatasetId)
            .build()
        private val latestDataset = DatasetTestBuilder()
            .with(datasetId = latestDatasetId)
            .build()
    }
}

@DisplayName("Given an InMemoryDatasetRepository")
class InMemoryDatasetRepositoryTest: DatasetRepositoryTest {
    override val repository = InMemoryDatasetRepository()
}

@DisplayName("Given a MockDatasetRepository")
class MockDatasetRepositoryTest: DatasetRepositoryTest {
    override val repository = MockDatasetRepository()
}