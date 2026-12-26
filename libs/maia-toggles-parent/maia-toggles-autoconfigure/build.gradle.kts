
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    api(project(":libs:maia-hazelcast-parent:maia-hazelcast"))
    api(project(":libs:maia-toggles-parent:maia-toggles-activation"))
    api(project(":libs:maia-toggles-parent:maia-toggles-api"))
    api(project(":libs:maia-toggles-parent:maia-toggles-domain"))
    api(project(":libs:maia-toggles-parent:maia-toggles-web"))

    implementation(project(":libs:maia-toggles-parent:maia-toggles-dao"))
    implementation(project(":libs:maia-toggles-parent:maia-toggles-repo"))
    implementation(project(":libs:maia-toggles-parent:maia-toggles-service"))

    implementation(project(":libs:maia-jdbc"))
    implementation(project(":libs:maia-json-autoconfigure"))
    implementation(project(":libs:maia-problem-parent:maia-problem"))

    implementation("tools.jackson.core:jackson-databind")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-flyway")

    annotationProcessor("org.springframework.boot:spring-boot-autoconfigure-processor:3.5.6")

    testImplementation("io.mockk:mockk")
    testImplementation("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-web")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}


