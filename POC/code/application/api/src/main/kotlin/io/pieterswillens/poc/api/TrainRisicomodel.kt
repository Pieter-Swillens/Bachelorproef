package io.pieterswillens.poc.api

import io.pieterswillens.poc.vocabulary.Presenter
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

fun interface TrainRisicomodel {
    fun trainRisicomodel(presenter: TrainRisicomodelPresenter)
}

interface TrainRisicomodelPresenter: Presenter {
    fun risicoModelGetraind(risicoModelId: RisicomodelId)
    fun nogGeenDatasetAangemaakt()
    fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
    fun geenModelVoldoetAanPrestatieEisen()
}
