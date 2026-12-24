plugins {
    id("fleet.java-conventions")
}

dependencies {
    api(project(":common"))
    api(libs.jakarta.validation.api)

    implementation(libs.spring.context)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot)
    implementation(libs.jackson.databind)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.validation)
    testRuntimeOnly(libs.junit.platform.launcher)
}
