import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    id("plutex.library-conventions")
    id("io.spring.dependency-management")
}

if (project.path.startsWith(":apps:")) {
    pluginManager.apply("plutex.pitest-conventions")
}

dependencyManagement {
    imports {
        mavenBom(SpringBootPlugin.BOM_COORDINATES)
    }
}
