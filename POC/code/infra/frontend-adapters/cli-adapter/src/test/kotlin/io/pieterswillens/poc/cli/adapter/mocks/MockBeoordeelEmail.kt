package io.pieterswillens.poc.cli.adapter.mocks

import io.pieterswillens.poc.api.BeoordeelEmail
import io.pieterswillens.poc.api.BeoordeelEmailInput
import io.pieterswillens.poc.api.BeoordeelEmailPresenter
import io.pieterswillens.poc.api.Uitlegpunt
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore

class MockBeoordeelEmail: BeoordeelEmail, MockApplicationApi<MockBeoordeelEmail.TestAction> {
    private var nextAction: TestAction? = null

    var receivedInput: BeoordeelEmailInput? = null
        private set

    var risicoscore: Risicoscore = DEFAULT_RISICOSCORE
    var uitleg: List<Uitlegpunt> = DEFAULT_UITLEG

    override fun beoordeelEmail(input: BeoordeelEmailInput, presenter: BeoordeelEmailPresenter) {
        this.receivedInput = input
        when (nextAction) {
            TestAction.RISICOSCORE_BEPAALD -> presenter.risicoscoreBepaald(risicoscore, uitleg)
            TestAction.EMAIL_KON_NIET_WORDEN_VERWERKT -> presenter.emailKonNietWordenVerwerkt()
            TestAction.NO_RISICOMODEL_AVAILABLE -> presenter.nogGeenRisicomodelGetraind()
            else -> error("Unknown MockBeoordeelEmail.TestAction: $nextAction")
        }
    }

    override fun setNextAction(action: TestAction) {
        this.nextAction = action
    }

    override fun reset() {
        nextAction = null
        receivedInput = null
        risicoscore = DEFAULT_RISICOSCORE
        uitleg = DEFAULT_UITLEG
    }

    enum class TestAction {
        RISICOSCORE_BEPAALD,
        EMAIL_KON_NIET_WORDEN_VERWERKT,
        NO_RISICOMODEL_AVAILABLE
    }

    companion object {
        private val DEFAULT_RISICOSCORE = Risicoscore(0.87)
        private val DEFAULT_UITLEG = listOf(Uitlegpunt(kenmerk = "A1_FROM_WIJKT_AF_VAN_REPLY_TO", bewijs = "Je antwoord wordt naar een ander adres gestuurd."))
    }
}
