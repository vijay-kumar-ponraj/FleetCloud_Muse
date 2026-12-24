plugins {
    id("fleet.java-conventions")
}

dependencies {
    api(project(":common"))
    api(libs.jakarta.validation.api)

    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.caffeine)

    testImplementation(testFixtures(project(":common")))
    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}
