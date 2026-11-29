
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    api(project(":libs:maia-hazelcast-parent:maia-hazelcast"))
    api(project(":libs:maia-toggles-parent:maia-toggles-activation"))
    api(project(":libs:maia-toggles-parent:maia-toggles-api"))
    api(project(":libs:maia-toggles-parent:maia-toggles-domain"))

    implementation(project(":libs:maia-toggles-parent:maia-toggles-dao"))
    implementation(project(":libs:maia-toggles-parent:maia-toggles-repo"))
    implementation(project(":libs:maia-toggles-parent:maia-toggles-service"))

    implementation(project(":libs:maia-jdbc"))

    implementation("tools.jackson.core:jackson-databind")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-flyway")

    annotationProcessor("org.springframework.boot:spring-boot-autoconfigure-processor:3.5.6")

}


