description = "tranco-adapter"

dependencies {
    implementation(project(":domain"))
    implementation(project(":vocabulary"))

    testImplementation(project(":test-doubles"))
    testImplementation(project(":guava-adapter"))
}
