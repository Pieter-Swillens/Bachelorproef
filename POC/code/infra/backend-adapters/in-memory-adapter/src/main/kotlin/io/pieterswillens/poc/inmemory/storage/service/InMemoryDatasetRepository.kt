package io.pieterswillens.poc.inmemory.storage

import io.pieterswillens.poc.domain.dataset.Dataset
import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.vocabulary.dataset.DatasetId
import kotlin.time.Clock
import kotlin.time.Instant

class InMemoryDatasetRepository: DatasetRepository {
    private val datasets: MutableMap<DatasetId, StorageDataset> = mutableMapOf()

    override fun getLatest(): Dataset? {
        return datasets.values
            .maxByOrNull { it.storageTime }
            ?.dataset
    }

    override fun save(aggregate: Dataset) {
        this.datasets[aggregate.datasetId] = StorageDataset(aggregate)
    }

    override fun get(id: DatasetId) = this.datasets[id]?.dataset

    data class StorageDataset(
        val dataset: Dataset,
        val storageTime: Instant = Clock.System.now()
    )
}

