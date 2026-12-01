package io.pieterswillens.poc.vocabulary

data class EmailDisplayName private constructor(val value: String) {
    companion object {
        fun from(value: String) = EmailDisplayName(value)
    }
}