package ru.astrainteractive.gradleplugin.property.util

import org.gradle.api.GradleException
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import ru.astrainteractive.gradle.property.api.PropertyValue
import ru.astrainteractive.gradle.property.api.klibsGradleProperty
import ru.astrainteractive.gradleplugin.property.mapping.DeveloperMapper
import ru.astrainteractive.gradleplugin.property.model.AndroidSdkInfo
import ru.astrainteractive.gradleplugin.property.model.Developer
import ru.astrainteractive.gradleplugin.property.model.JInfo
import ru.astrainteractive.gradleplugin.property.model.ProjectInfo
import ru.astrainteractive.gradleplugin.property.model.PublishInfo
import ru.astrainteractive.gradleplugin.property.model.PublishRepository

val PropertyValue.stringOrNull: String?
    get() = getValue().getOrNull()
val PropertyValue.stringOrEmpty: String
    get() = stringOrNull.orEmpty()
val PropertyValue.requireString: String
    get() = getValue().getOrThrow()

val PropertyValue.booleanOrNull: Boolean?
    get() = stringOrNull?.toBooleanStrictOrNull()

val PropertyValue.boolean: Result<Boolean>
    get() = getValue().mapCatching(String::toBooleanStrict)

val PropertyValue.requireBool: Boolean
    get() = boolean.getOrThrow()

val PropertyValue.int: Result<Int>
    get() = getValue().mapCatching { it.toInt() }

val PropertyValue.intOrNull: Int?
    get() = int.getOrNull()

val PropertyValue.requireInt: Int
    get() = int.getOrThrow()

val PropertyValue.jvmTarget: Result<JvmTarget>
    get() = getValue().mapCatching { JvmTarget.fromTarget(requireString) }

val PropertyValue.requireJvmTarget: JvmTarget
    get() = jvmTarget.getOrThrow()

val PropertyValue.javaVersion: Result<JavaVersion>
    get() = getValue().mapCatching { JavaVersion.toVersion(requireInt) }

val PropertyValue.requireJavaVersion: JavaVersion
    get() = javaVersion.getOrThrow()

val Project.requireAndroidSdkInfo: AndroidSdkInfo
    get() = AndroidSdkInfo(
        compile = klibsGradleProperty("android.sdk.compile").requireInt,
        min = klibsGradleProperty("android.sdk.min").requireInt,
        target = klibsGradleProperty("android.sdk.target").requireInt
    )

val Project.requireJinfo: JInfo
    get() = JInfo(
        ktarget = klibsGradleProperty("java.ktarget").requireJvmTarget,
        jtarget = klibsGradleProperty("java.target").requireJavaVersion,
        jsource = klibsGradleProperty("java.source").requireJavaVersion,
        useToolchain = klibsGradleProperty("java.use_toolchain").booleanOrNull ?: false
    )

val Project.requireProjectInfo: ProjectInfo
    get() = ProjectInfo(
        name = klibsGradleProperty("project.name").requireString,
        group = klibsGradleProperty("project.group").requireString,
        versionString = klibsGradleProperty("project.version.string").requireString,
        description = klibsGradleProperty("project.description").requireString,
        url = klibsGradleProperty("project.url").requireString,
        developersList = klibsGradleProperty("project.developers").requireDevelopers,
    )

val Project.requireVersionCode: Int
    get() = klibsGradleProperty("project.version.code").requireInt

val Project.requirePublishInfo: PublishInfo
    get() = PublishInfo(
        libraryName = klibsGradleProperty("publish.name").requireString,
        description = klibsGradleProperty("publish.description").requireString,
        gitHubOrganization = klibsGradleProperty("publish.repo.org").requireString,
        gitHubName = klibsGradleProperty("publish.repo.name").requireString,
        license = klibsGradleProperty("publish.license").requireString,
        publishGroupId = klibsGradleProperty("publish.groupId").requireString,
        automaticRelease = klibsGradleProperty("publish.automaticRelease")
            .stringOrNull
            ?.toBooleanStrictOrNull()
            ?: false,
    )

private const val MAVEN_CENTRAL = "mavenCentral"

private fun Project.requirePublishRepository(name: String): PublishRepository {
    if (name == MAVEN_CENTRAL) return PublishRepository.MavenCentral
    val brokenNameRule = when {
        name.equals(MAVEN_CENTRAL, ignoreCase = true) -> "must be spelled $MAVEN_CENTRAL"
        !name.all(Char::isLetterOrDigit) -> "must have letters and digits only, e.g. githubPackages"
        else -> null
    }
    if (brokenNameRule != null) {
        throw GradleException("${klibsGradleProperty("publish.repositories").key}: repository $name $brokenNameRule")
    }
    val urlProperty = klibsGradleProperty("publish.repositories.$name.url")
    return PublishRepository.Maven(
        name = name,
        url = urlProperty.stringOrNull
            ?.takeIf(String::isNotBlank)
            ?: throw GradleException("Publish repository $name has no url: set ${urlProperty.key}"),
        snapshotUrl = klibsGradleProperty("publish.repositories.$name.snapshotUrl")
            .stringOrNull
            ?.takeIf(String::isNotBlank)
    )
}

val Project.requirePublishRepositories: List<PublishRepository>
    get() {
        val namesProperty = klibsGradleProperty("publish.repositories")
        val names = namesProperty.stringOrNull ?: return listOf(PublishRepository.MavenCentral)
        return names.split(",")
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .ifEmpty { throw GradleException("${namesProperty.key} names no repository") }
            .map(this::requirePublishRepository)
    }

val PropertyValue.developers: Result<List<Developer>>
    get() = getValue().mapCatching(DeveloperMapper::parseDevelopers)

val PropertyValue.requireDevelopers: List<Developer>
    get() = developers.getOrThrow()
