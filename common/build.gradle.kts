plugins {
    id("fleet.java-conventions")
}

dependencies {
    api(platform(libs.spring.boot.bom))
    api(libs.jakarta.persistence.api)
    api(libs.jakarta.validation.api)
    api(libs.slf4j.api)

    implementation(libs.hibernate.core)
    implementation(libs.jackson.databind)

    testImplementation(libs.logback.classic)
    testImplementation(libs.spring.boot.starter.data.jpa.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.spring.boot.starter.validation)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgresql)
    testRuntimeOnly(libs.postgresql)
    testRuntimeOnly(libs.junit.platform.launcher)
}
