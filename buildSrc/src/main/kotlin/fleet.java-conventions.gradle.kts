// The settings that every module shares.
plugins {
    `java-library`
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
