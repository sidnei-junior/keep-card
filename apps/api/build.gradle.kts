import net.ltgt.gradle.errorprone.errorprone

plugins {
    java
    jacoco
    checkstyle
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.diffplug.spotless") version "8.12.0"
    id("net.ltgt.errorprone") version "5.2.0"
}

group = "com.keepcard"
version = "0.0.1-SNAPSHOT"
description = "keep-card API"

val integrationTag = "integration"
val minimumCoverage = "0.80".toBigDecimal()
val coverageExclusions = listOf("com/keepcard/ApiApplication.class")

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

extra["springModulithVersion"] = "2.2.0"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.springframework.modulith:spring-modulith-starter-core")
    implementation("org.springframework.modulith:spring-modulith-starter-jdbc")
    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("org.springframework.modulith:spring-modulith-actuator")

    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.springframework.modulith:spring-modulith-starter-test")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    errorprone("com.google.errorprone:error_prone_core:2.53.0")
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.modulith:spring-modulith-bom:${property("springModulithVersion")}")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror", "-parameters"))
    options.errorprone.disableWarningsInGeneratedCode = true
}

spotless {
    java {
        palantirJavaFormat("2.103.0")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint()
    }
}

checkstyle {
    toolVersion = "14.4.0"
    maxWarnings = 0
}

tasks.named("checkstyleTest") {
    enabled = false
}

tasks.bootJar {
    archiveFileName = "api.jar"
}

tasks.register("downloadDependencies") {
    description = "Downloads everything bootJar needs, so the image build can run offline."
    group = "build setup"
    val classpaths =
        listOf("compileClasspath", "annotationProcessor", "productionRuntimeClasspath")
            .map {
                configurations
                    .named(it)
                    .get()
                    .incoming.files
            }
    doLast {
        classpaths.forEach { it.files }
    }
}

tasks.test {
    useJUnitPlatform {
        excludeTags(integrationTag)
    }
}

val integrationTest =
    tasks.register<Test>("integrationTest") {
        description = "Runs integration tests (requires Docker)."
        group = "verification"
        testClassesDirs =
            sourceSets.test
                .get()
                .output.classesDirs
        classpath = sourceSets.test.get().runtimeClasspath
        useJUnitPlatform {
            includeTags(integrationTag)
        }
        shouldRunAfter(tasks.test)
    }

tasks.register("lint") {
    description = "Checks formatting, static analysis and compiler warnings."
    group = "verification"
    dependsOn("spotlessCheck", "checkstyleMain", "compileJava", "compileTestJava")
}

tasks.jacocoTestReport {
    executionData(layout.buildDirectory.files("jacoco/test.exec", "jacoco/integrationTest.exec"))
    dependsOn(tasks.test, integrationTest)
    reports {
        xml.required = true
        html.required = true
    }
    classDirectories.setFrom(
        sourceSets.main
            .get()
            .output.asFileTree
            .matching { exclude(coverageExclusions) },
    )
}

tasks.jacocoTestCoverageVerification {
    executionData(layout.buildDirectory.files("jacoco/test.exec", "jacoco/integrationTest.exec"))
    dependsOn(tasks.test, integrationTest)
    classDirectories.setFrom(
        sourceSets.main
            .get()
            .output.asFileTree
            .matching { exclude(coverageExclusions) },
    )
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = minimumCoverage
            }
        }
    }
}

tasks.check {
    dependsOn(integrationTest, tasks.jacocoTestCoverageVerification)
}
