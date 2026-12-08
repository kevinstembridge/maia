plugins {
    id("maia.kotlin-library-conventions")
}


dependencies {

    api(platform(project(":maia-platform")))

    api("com.fasterxml.jackson.core:jackson-annotations")
    api("org.slf4j:slf4j-api")

    implementation("org.hibernate.validator:hibernate-validator") // TODO KNS use jakarta.validation directly instead of hibernate

    testImplementation("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}
