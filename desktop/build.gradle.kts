plugins {
    application
}

// Import the existing Swing sources as a Java module in Android Studio.
sourceSets {
    main {
        java.setSrcDirs(listOf(rootProject.file("src")))
        resources.setSrcDirs(listOf(rootProject.file("src")))
        resources.include("images/**", "videos/**")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(11)
}

application {
    mainClass.set("edu.hitsz.application.Main")
}

// The original resource and scoreboard paths are relative to the project root.
tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}
