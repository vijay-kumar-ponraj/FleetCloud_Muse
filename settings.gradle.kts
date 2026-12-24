rootProject.name = "fleet-cloud"

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

include("common", "permissions", "fleet-health", "releases", "app")

// The brief requires the folder names a, b and c.
project(":permissions").projectDir = file("a")
project(":fleet-health").projectDir = file("b")
project(":releases").projectDir = file("c")
