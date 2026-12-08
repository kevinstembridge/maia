
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    api(project(":libs:maia-common"))
    api(project(":libs:maia-props-parent:maia-props-service"))
    api(project(":libs:maia-props-parent:maia-props-domain"))
    api(project(":libs:maia-webapp:maia-webapp-domain"))

    api("org.springframework.boot:spring-boot-starter-security")
    api("org.springframework.boot:spring-boot-starter-web")

    testImplementation(project(":libs:maia-webapp:maia-webapp-app"))
    testImplementation("org.assertj:assertj-core")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.junit.jupiter:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}
