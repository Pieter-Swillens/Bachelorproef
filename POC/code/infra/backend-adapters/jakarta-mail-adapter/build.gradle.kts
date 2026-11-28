description = "jakarta-mail-adapter"

dependencies {
    implementation(project(":domain"))
    implementation(project(":vocabulary"))

    testImplementation(project(":test-doubles"))

    implementation(libs.bundles.jakartaMail)
}