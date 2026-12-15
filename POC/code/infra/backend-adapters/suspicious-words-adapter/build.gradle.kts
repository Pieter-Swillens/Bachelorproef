description = "suspicious-words-adapter"

dependencies {
    implementation(project(":domain"))
    implementation(project(":vocabulary"))

    testImplementation(project(":test-doubles"))
}
