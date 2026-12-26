
plugins {
    id("maia.kotlin-library-conventions")
}


dependencies {

    api(platform(project(":maia-platform")))

    api(project(":libs:maia-file-storage-parent:maia-file-storage-dao"))
    api(project(":libs:maia-file-storage-parent:maia-file-storage-domain"))

    implementation("commons-io:commons-io")
    implementation("jakarta.xml.bind:jakarta.xml.bind-api")
    implementation("software.amazon.awssdk:s3") {
        // Only the blocking client is used
        exclude(group = "software.amazon.awssdk", module = "netty-nio-client")
    }

    testImplementation(project(":libs:maia-testing:maia-testing-postgresql"))
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.postgresql:postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}
