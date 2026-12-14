plugins { application }

dependencies {
    implementation(project(":protocol"))
    testImplementation(libs.junit)
}
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}
application { mainClass.set("edu.hitsz.server.GameServer") }
