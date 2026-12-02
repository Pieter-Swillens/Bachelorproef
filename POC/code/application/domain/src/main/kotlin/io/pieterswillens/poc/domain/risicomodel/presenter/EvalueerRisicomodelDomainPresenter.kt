package io.pieterswillens.poc.domain.risicomodel.presenter

import io.pieterswillens.poc.vocabulary.Presenter

interface EvalueerRisicomodelDomainPresenter: Presenter {
    fun nogGeenDatasetAangemaakt()
    fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
}
