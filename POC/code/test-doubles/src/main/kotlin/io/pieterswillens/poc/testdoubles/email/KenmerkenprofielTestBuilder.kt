package io.pieterswillens.poc.testdoubles.email

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import kotlin.random.Random

object KenmerkenprofielTestBuilder {

    fun build(): Map<DetectiekenmerkId, ExtractieResult> {
        return DetectiekenmerkId.entries.associateWith { ExtractieResult.NietAfwijkend }
    }

    fun buildStandardized(): Map<DetectiekenmerkId, Double> {
        return DetectiekenmerkId.entries.associateWith { Random.nextDouble() }
    }

}