
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    api(project(":libs:maia-contact-parent:maia-contact-autoconfigure"))
    api(project(":libs:maia-contact-parent:maia-contact-dao"))
    api(project(":libs:maia-contact-parent:maia-contact-repo"))
    api(project(":libs:maia-contact-parent:maia-contact-service"))

    implementation("org.springframework.boot:spring-boot-starter")

}
