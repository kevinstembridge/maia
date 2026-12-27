
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    implementation(project(":libs:maia-common"))
    api(project(":libs:maia-domain"))
    api(project(":libs:maia-mail-parent:maia-mail"))
    api("com.sendgrid:sendgrid-java")
    implementation("org.slf4j:slf4j-api")
    implementation("org.springframework.boot:spring-boot")

    testImplementation("io.mockk:mockk")
    testImplementation("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}
