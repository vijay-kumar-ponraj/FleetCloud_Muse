// Measures the coverage of every module together, and fails the build when it is too low.
plugins {
    java
    `jacoco-report-aggregation`
}

// Coverage must stay above this share of lines and of branches. The aim is more than 0.98.
val lowestAllowed = "0.9501".toBigDecimal()

// The aggregation plugin registers this report for the tests of this module and of those it depends on.
val report = tasks.named<JacocoReport>("testCodeCoverageReport") {
    reports.xml.required = true
}

val verification = tasks.register<JacocoCoverageVerification>("coverageVerification") {
    dependsOn(report)
    dependsOn(rootProject.subprojects.map { "${it.path}:test" })
    executionData.from(report.map { it.executionData })
    classDirectories.from(report.map { it.classDirectories })
    sourceDirectories.from(report.map { it.sourceDirectories })
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = lowestAllowed
            }
            limit {
                counter = "BRANCH"
                minimum = lowestAllowed
            }
        }
    }
}

tasks.named("check") {
    dependsOn(verification)
}

// Every full test run is checked. A run of selected tests cannot reach the limit, so it is not.
val selectedTestsOnly = gradle.startParameter.taskNames.contains("--tests")

rootProject.subprojects.forEach { module ->
    module.tasks.withType<Test>().configureEach {
        if (!selectedTestsOnly) {
            finalizedBy(verification)
        }
    }
}
