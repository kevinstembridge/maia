
plugins {
    id("maia.kotlin-library-conventions")
}


dependencies {

    api("org.slf4j:slf4j-api")
    api(project(":libs:maia-domain"))
    api("org.springframework.boot:spring-boot-starter-thymeleaf")

    implementation(project(":libs:maia-common"))

    testImplementation("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}
