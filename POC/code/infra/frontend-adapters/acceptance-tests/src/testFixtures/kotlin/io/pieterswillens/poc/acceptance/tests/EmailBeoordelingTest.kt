package io.pieterswillens.poc.acceptance.tests

import io.pieterswillens.poc.acceptance.tests.presenters.BeoordeelEmailTestPresenter
import io.pieterswillens.poc.acceptance.tests.traits.RisicomodelTraits
import io.pieterswillens.poc.api.BeoordeelEmailInput
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

interface EmailBeoordelingTest: RisicomodelTraits {
    val emailInput: ByteArray

    @Test
    fun `when testing the flow of the beoordeling of an email`() {
        givenEenGetraindRisicomodel()
        val aantalGeregistreerdeEmails = context.emailRepository.list().size

        val presenter = BeoordeelEmailTestPresenter()
        context.beoordeelEmail.beoordeelEmail(BeoordeelEmailInput(content = emailInput), presenter)

        assertThat(presenter.presentedRisicoscore.value).isBetween(0.0, 1.0)
        assertThat(context.emailRepository.list()).hasSize(aantalGeregistreerdeEmails)
    }
}
