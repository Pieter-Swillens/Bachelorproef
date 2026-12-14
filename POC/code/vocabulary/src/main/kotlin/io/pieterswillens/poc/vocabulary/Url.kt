package io.pieterswillens.poc.vocabulary

data class Url private constructor(val value: String) {
    companion object {
        fun from(value: String) = Url(value.trim())
    }
}
