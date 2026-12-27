
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    api(project(":libs:maia-mail-parent:maia-mail"))
    api(project(":libs:maia-mail-parent:maia-sendgrid"))
    implementation("org.springframework.boot:spring-boot-starter")

    testImplementation("io.mockk:mockk")
    testImplementation("org.springframework.boot:spring-boot-starter-test")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}


