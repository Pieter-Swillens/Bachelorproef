package io.pieterswillens.poc.acceptance.tests.presenters

import io.pieterswillens.poc.api.BeoordeelEmailPresenter
import io.pieterswillens.poc.api.Uitlegpunt
import io.pieterswillens.poc.testdoubles.TestUtils
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore

class BeoordeelEmailTestPresenter: BeoordeelEmailPresenter {
    lateinit var presentedRisicoscore: Risicoscore
    lateinit var presentedUitleg: List<Uitlegpunt>

    override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) {
        presentedRisicoscore = risicoscore
        presentedUitleg = uitleg
    }

    override fun emailKonNietWordenVerwerkt() = TestUtils.fail()
    override fun nogGeenRisicomodelGetraind() = TestUtils.fail()
}
