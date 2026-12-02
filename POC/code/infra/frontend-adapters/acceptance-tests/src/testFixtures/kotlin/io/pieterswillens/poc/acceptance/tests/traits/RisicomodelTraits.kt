package io.pieterswillens.poc.acceptance.tests.traits

import io.pieterswillens.poc.acceptance.tests.presenters.CreeerDatasetTestPresenter
import io.pieterswillens.poc.acceptance.tests.presenters.TrainRisicomodelTestPresenter
import io.pieterswillens.poc.vocabulary.dataset.Seed

interface RisicomodelTraits: DatasetTraits {

    fun givenAGeregistreerdeDataset() {
        givenAValidSampleSet()
        context.creeerDataset.creeerDataset(
            seed = Seed.DEFAULT,
            presenter = CreeerDatasetTestPresenter()
        )
    }

    fun givenEenGetraindRisicomodel() {
        givenAGeregistreerdeDataset()
        context.trainRisicomodel.trainRisicomodel(TrainRisicomodelTestPresenter())
    }
}