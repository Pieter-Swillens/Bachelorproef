package io.pieterswillens.poc.testdoubles.email

import io.pieterswillens.poc.domain.email.ports.MerknaamService

class MockMerknaamService(private val merken: Set<String>) : MerknaamService {

    constructor(vararg merken: String) : this(merken.toSet())

    var timesCalled = 0
        private set

    override fun bekendeMerken(): Set<String> {
        timesCalled++
        return merken
    }
}
