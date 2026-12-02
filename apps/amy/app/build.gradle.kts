plugins {
    id("maia.kotlin-spring-conventions")
}


dependencies {

    implementation(platform(project(":maia-platform")))

    implementation(project(":libs:maia-jdbc"))
    implementation(project(":libs:maia-problem-parent:maia-problem-starter"))
    implementation(project(":libs:maia-props-parent:maia-props-starter"))
    implementation(project(":libs:maia-webapp:maia-webapp-app"))
    implementation(project(":apps:amy:repo"))
    implementation(project(":apps:amy:service"))
    implementation(project(":apps:amy:web"))

    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("tools.jackson.module:jackson-module-kotlin")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation(project(":libs:maia-jdbc"))
    testImplementation(project(":libs:maia-testing:maia-testing-postgresql"))
    testImplementation(project(":apps:amy:domain"))
    testImplementation(project(":apps:amy:repo"))

    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation("org.springframework.boot:spring-boot-starter-jdbc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}


tasks.withType<Test>().configureEach {
    // The PostgreSQL JDBC driver opens each session in the JVM's time zone, so run the whole suite in UTC.
    jvmArgs("-Duser.timezone=UTC")
}
