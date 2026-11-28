package io.pieterswillens.poc.acceptance.tests

import io.pieterswillens.poc.acceptance.tests.config.AcceptanceTest
import io.pieterswillens.poc.acceptance.tests.config.BlackboxApplicationContext
import org.junit.jupiter.api.DisplayName

@DisplayName("Given an application api to train a risicoscore")
class BlackboxRisicomodelTest: AcceptanceTest, RisicomodelTest {
    override val context = BlackboxApplicationContext.context
}