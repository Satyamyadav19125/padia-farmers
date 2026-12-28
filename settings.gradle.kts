pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "PadiaFarmers"
include(":app", ":advisor")   // advisor: the Agro advisor, with its offline voice
