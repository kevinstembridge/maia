
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    api(project(":libs:maia-props-parent:maia-props-api"))
    api(project(":libs:maia-props-parent:maia-props-repo"))
    api(project(":libs:maia-props-parent:maia-props-service"))
    api(project(":libs:maia-props-parent:maia-props-web"))
    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-flyway")

    annotationProcessor("org.springframework.boot:spring-boot-autoconfigure-processor:3.5.6")

    testImplementation("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.springframework.boot:spring-boot-starter-test")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}


