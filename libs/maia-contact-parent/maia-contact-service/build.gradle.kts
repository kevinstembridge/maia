
plugins {
    id("maia.kotlin-library-spring-conventions")
}


dependencies {

    api(project(":libs:maia-contact-parent:maia-contact-domain"))

    implementation(project(":libs:maia-contact-parent:maia-contact-repo"))
    implementation(project(":libs:maia-contact-parent:maia-contact-dao"))

    implementation("org.springframework:spring-tx")

}
