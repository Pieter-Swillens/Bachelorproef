rootProject.name = "POC"

dependencyResolutionManagement {

    versionCatalogs {
        // libs.versions.toml discovered automagically
        create("testlibs") {
            from(files("gradle/testlibs.versions.toml"))
        }
    }
}

include(":domain")
project(":domain").projectDir = file("code/application/domain")
include(":use-cases")
project(":use-cases").projectDir = file("code/application/use-cases")
include(":api")
project(":api").projectDir = file("code/application/api")

include(":guava-adapter")
project(":guava-adapter").projectDir = file("code/infra/backend-adapters/guava-adapter")
include(":jakarta-mail-adapter")
project(":jakarta-mail-adapter").projectDir = file("code/infra/backend-adapters/jakarta-mail-adapter")
include(":tranco-adapter")
project(":tranco-adapter").projectDir = file("code/infra/backend-adapters/tranco-adapter")
include(":suspicious-words-adapter")
project(":suspicious-words-adapter").projectDir = file("code/infra/backend-adapters/suspicious-words-adapter")
include(":tribuo-adapter")
project(":tribuo-adapter").projectDir = file("code/infra/backend-adapters/tribuo-adapter")
include(":in-memory-adapter")
project(":in-memory-adapter").projectDir = file("code/infra/backend-adapters/in-memory-adapter")

include(":acceptance-tests-adapter")
project(":acceptance-tests-adapter").projectDir = file("code/infra/frontend-adapters/acceptance-tests")
include(":cli-adapter")
project(":cli-adapter").projectDir = file("code/infra/frontend-adapters/cli-adapter")

include(":test-doubles")
project(":test-doubles").projectDir = file("code/test-doubles")
include(":vocabulary")
project(":vocabulary").projectDir = file("code/vocabulary")
include(":scripts")
project(":scripts").projectDir = file("code/scripts")

include(":main")
project(":main").projectDir = file("code/main")