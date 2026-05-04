plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.selenium.java)

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    implementation(libs.guava)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

application {
    mainClass = "se.ifmo.App"
}

tasks.named<Test>("test") {
    useJUnitPlatform()

    listOf(
        "selenium.remoteUrl",
        "xtool.browsers",
        "xtool.baseUrl",
        "xtool.auth.login",
        "xtool.auth.password",
    ).forEach { propertyName ->
        System.getProperty(propertyName)?.let {
            systemProperty(propertyName, it)
        }
    }

    testLogging {
        events("passed", "skipped", "failed")
    }
}
