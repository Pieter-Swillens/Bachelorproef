package io.pieterswillens.poc.domain.dataset

import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId

// TODO: introduce sample id instead of reusing emailId as identifier?
data class Sample(
    val emailId: EmailId,
    val bestandsnaam: String,
    val aard: EmailAard
)