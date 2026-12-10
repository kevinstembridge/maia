plugins {
    id("maia.kotlin-spring-conventions")
}


dependencies {

    implementation(platform(project(":maia-platform")))

    implementation(project(":libs:maia-http"))
    implementation(project(":libs:maia-jdbc"))
    implementation(project(":libs:maia-problem-parent:maia-problem-starter"))
    implementation(project(":libs:maia-hazelcast-parent:maia-hazelcast-starter"))
    implementation(project(":libs:maia-props-parent:maia-props-starter"))
    implementation(project(":libs:maia-toggles-parent:maia-toggles-starter"))
    implementation(project(":libs:maia-webapp:maia-webapp-app"))
    implementation(project(":apps:amy:repo"))
    implementation(project(":apps:amy:service"))
    implementation(project(":apps:amy:web"))
    // The fake Jira the `fake-jira` Spring profile starts; nothing uses it unless that profile is active
    implementation(project(":apps:amy:fake-jira"))

    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-hazelcast")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("tools.jackson.module:jackson-module-kotlin")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation(project(":libs:maia-jdbc"))
    testImplementation(project(":libs:maia-testing:maia-testing-postgresql"))
    testImplementation(project(":libs:maia-web-testing"))
    testImplementation(project(":apps:amy:domain"))
    testImplementation(project(":apps:amy:repo"))
    testImplementation(project(":apps:amy:fake-jira"))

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


val playwrightHeadless = providers.gradleProperty("playwright.headless").orElse(providers.systemProperty("playwright.headless")).orElse("false")


// Playwright ships browser builds for specific Ubuntu releases only. On a newer Ubuntu it refuses to install
// ("does not support chromium on ubuntuNN.NN-x64"), so fall back to the 24.04 build, which runs there.
// An explicit PLAYWRIGHT_HOST_PLATFORM_OVERRIDE in the environment always wins.
val playwrightPlatformOverride: String? = run {
    val osRelease = file("/etc/os-release")
    if (System.getenv("PLAYWRIGHT_HOST_PLATFORM_OVERRIDE") != null || !osRelease.isFile) return@run null
    val fields = osRelease.readLines()
        .filter { it.contains('=') }
        .associate { it.substringBefore('=') to it.substringAfter('=').trim('"') }
    val version = fields["VERSION_ID"]?.split('.')?.mapNotNull { it.toIntOrNull() }
    if (fields["ID"] == "ubuntu" && version != null && version.size >= 2 && version[0] > 24) "ubuntu24.04-x64" else null
}


tasks.withType<Test>().configureEach {
    systemProperty("playwright.headless", playwrightHeadless.get())
    playwrightPlatformOverride?.let { environment("PLAYWRIGHT_HOST_PLATFORM_OVERRIDE", it) }
    // The PostgreSQL JDBC driver opens each session in the JVM's time zone, so run the whole suite in UTC.
    jvmArgs("-Duser.timezone=UTC")
}


// The Angular app is built into this module's static resources, so it must be finished before they are packaged.
tasks.processResources {
    dependsOn(":apps:amy:ui:buildAngularApp")
}


// The 5,000-issue payload and time measurement is slow and not a pass/fail gate for ordinary builds. Run it on demand:
//   ./gradlew :apps:amy:app:measureChartData
// It writes build/measurements/chart-data.json and prints the numbers.
tasks.test {
    useJUnitPlatform {
        excludeTags("measurement", "live-measurement")
    }
}


val measureChartData by tasks.registering(Test::class) {
    group = "verification"
    description = "Measures the chart-data payload and backend time for a generated 5,000-issue Jira project"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("measurement")
    }
    testLogging {
        showStandardStreams = true
    }
    // Always run: the numbers are the point, so a cached result is no use
    outputs.upToDateWhen { false }
}


// The same measurement against a real Jira site, opt-in. Needs AMY_JIRA_BASE_URL, AMY_JIRA_EMAIL and AMY_JIRA_TOKEN in the
// environment (optionally AMY_JIRA_PROJECT, AMY_JIRA_BOARD_ID) and -Pamy.jira.live=true; without them it skips:
//   ./gradlew :apps:amy:app:measureLiveChartData -Pamy.jira.live=true
// It writes numbers only to build/measurements/chart-data-live.json.
val measureLiveChartData by tasks.registering(Test::class) {
    group = "verification"
    description = "Measures the chart-data payload and backend time against a real Jira project (needs -Pamy.jira.live=true)"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("live-measurement")
    }
    systemProperty("amy.jira.live", providers.gradleProperty("amy.jira.live").orElse("false").get())
    testLogging {
        showStandardStreams = true
    }
    outputs.upToDateWhen { false }
}
