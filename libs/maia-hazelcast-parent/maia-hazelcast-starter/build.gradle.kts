plugins {
    id("maia.kotlin-library-spring-conventions")
}

dependencies {

    api(project(":libs:maia-hazelcast-parent:maia-hazelcast"))
    api(project(":libs:maia-hazelcast-parent:maia-hazelcast-autoconfigure"))

    implementation("org.springframework.boot:spring-boot-starter")

}
