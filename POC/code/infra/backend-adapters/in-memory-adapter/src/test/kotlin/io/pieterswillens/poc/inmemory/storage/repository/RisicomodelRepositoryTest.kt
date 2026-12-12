package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.risicomodel.*
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicomodelRepository
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface RisicomodelRepositoryTest {
    val repository: RisicomodelRepository

    @Test
    fun `when saving a risicomodel aggregate then it should be saved`() {
        repository.save(aRisicomodel)

        assertThat(repository.get(risicomodelId)).isEqualTo(aRisicomodel)
    }

    @Test
    fun `when trying to get a non existing email then nothing should be returned`() {
        val nonExistingRisicomodelId = RisicomodelId.createNew()

        repository.save(aRisicomodel)

        assertThat(repository.get(nonExistingRisicomodelId)).isNull()
    }

    @Test
    fun `when no risicomodel has been saved then there is no latest risicomodel`() {
        assertThat(repository.getLatest()).isNull()
    }

    @Test
    fun `when multiple risicomodellen have been saved then the last saved one is the latest`() {
        repository.save(aRisicomodel)
        repository.save(anotherRisicomodel)

        assertThat(repository.getLatest()).isEqualTo(anotherRisicomodel)
    }

    private companion object {
        private val risicomodelId = RisicomodelId.createNew()

        private val anotherRisicomodel = Risicomodel.fromSnapshot(
            RisicomodelSnapshot(
                risicomodelId = RisicomodelId.createNew(),
                standardisatieParameters = emptyMap(),
                detectiekenmerkGewichten = emptyMap(),
                modelArtefact = ModelArtefact("".toByteArray()),
                hyperParameters = HyperParameters(
                    gebruikteCost = 0.1,
                    crossValidatieResultaten = emptyList()
                ),
                beslissingsdrempel = Beslissingsdrempel(0.5)
            )
        )

        private val aRisicomodel = Risicomodel.fromSnapshot(
            RisicomodelSnapshot(
                risicomodelId = risicomodelId,
                standardisatieParameters = emptyMap(),
                detectiekenmerkGewichten = emptyMap(),
                modelArtefact = ModelArtefact("".toByteArray()),
                hyperParameters = HyperParameters(
                    gebruikteCost = 0.1,
                    crossValidatieResultaten = emptyList()
                ),
                beslissingsdrempel = Beslissingsdrempel(0.5)
            )
        )
    }
}

@DisplayName("Given an InMemoryRisicomodelRepository")
class InMemoryRisicomodelRepositoryTest: RisicomodelRepositoryTest {
    override val repository = InMemoryRisicomodelRepository()
}

@DisplayName("Given a MockRisicomodelRepository")
class MockRisicomodelRepositoryTest: RisicomodelRepositoryTest {
    override val repository = MockRisicomodelRepository()
}