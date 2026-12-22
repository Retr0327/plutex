import io.plutex.build.catalogVersion

plugins {
    java
    id("info.solidsoft.pitest")
}

val entities = sourceSets["main"].allJava.matching {
    include("io/plutex/**/entity/**/*.java")
}

pitest {
    pitestVersion.set(catalogVersion("pitest-core"))
    junit5PluginVersion.set(catalogVersion("pitest-junit5"))
    targetClasses.set(setOf("io.plutex.*.entity.*"))
    targetTests.set(setOf("io.plutex.*.entity.*Test*", "io.plutex.*.usecase.service.*ServiceTest*"))
    avoidCallsTo.set(setOf("io.plutex.core.dbc"))
    excludedMethods.set(setOf("_*"))
    mutators.set(setOf("DEFAULTS", "-TRUE_RETURNS"))
    mutationThreshold.set(75)
    testStrengthThreshold.set(80)
    outputFormats.set(setOf("HTML", "XML"))
    timestampedReports.set(false)
}

tasks.named("pitest") {
    onlyIf("the app contains domain entities") { !entities.isEmpty }
}
