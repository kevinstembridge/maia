
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    implementation(project(":libs:maia-contact-parent:maia-contact-dao"))
    implementation(project(":libs:maia-contact-parent:maia-contact-repo"))
    implementation(project(":libs:maia-contact-parent:maia-contact-service"))

    implementation(project(":libs:maia-jdbc"))

    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")

}
