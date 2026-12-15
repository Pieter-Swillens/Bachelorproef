package io.pieterswillens.poc.testdoubles.email

import io.pieterswillens.poc.domain.email.ports.VerdachteWoordenService

class MockVerdachteWoordenService(private val woorden: Set<String>) : VerdachteWoordenService {

    constructor(vararg woorden: String) : this(woorden.toSet())

    var timesCalled = 0
        private set

    override fun verdachteWoorden(): Set<String> {
        timesCalled++
        return woorden
    }
}
