// The settings that every module shares.
plugins {
    `java-library`
    jacoco
}

jacoco {
    // The first version that reads Java 25 classes fully.
    toolVersion = "0.8.14"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.withType<JavaCompile>().configureEach {
    // Spring reads the names of request parameters and path variables from the class files.
    options.compilerArgs.add("-parameters")
}
