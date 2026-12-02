plugins {
    id("maia.kotlin-spring-conventions")
}


dependencies {

    implementation(platform(project(":maia-platform")))

    implementation(project(":apps:amy:repo"))
    implementation(project(":apps:amy:service"))
    implementation(project(":apps:amy:web"))

    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("tools.jackson.module:jackson-module-kotlin")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation(project(":libs:maia-testing:maia-testing-postgresql"))

    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation("org.springframework.boot:spring-boot-starter-jdbc-test")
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
