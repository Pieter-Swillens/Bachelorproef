description = "tribuo-adapter"

dependencies {
    implementation(project(":domain"))
    implementation(project(":vocabulary"))
    implementation(libs.bundles.tribuo)

    testImplementation(project(":test-doubles"))
}