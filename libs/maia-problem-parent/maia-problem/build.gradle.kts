
plugins {
    id("maia.kotlin-library-conventions")
}


dependencies {

    api(platform(project(":maia-platform")))

    api(project(":libs:maia-common"))
    api(project(":libs:maia-props-parent:maia-props-api"))

    api("jakarta.validation:jakarta.validation-api")
    api("org.springframework:spring-web")

    testImplementation("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}
