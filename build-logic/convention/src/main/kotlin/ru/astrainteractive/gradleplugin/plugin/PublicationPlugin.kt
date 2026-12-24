package ru.astrainteractive.gradleplugin.plugin

import com.vanniktech.maven.publish.DeploymentValidation
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.credentials.PasswordCredentials
import org.gradle.api.publish.PublishingExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.credentials
import ru.astrainteractive.gradle.property.api.gradleProperty
import ru.astrainteractive.gradleplugin.property.model.PublishRepository
import ru.astrainteractive.gradleplugin.property.util.requireProjectInfo
import ru.astrainteractive.gradleplugin.property.util.requirePublishInfo
import ru.astrainteractive.gradleplugin.property.util.requirePublishRepositories

class PublicationPlugin : Plugin<Project> {
    private fun Project.canSignPublication(): Boolean {
        val hasEnvMavenUsername = gradleProperty("ORG_GRADLE_PROJECT_mavenCentralUsername")
            .getValue()
            .isSuccess
        val hasGradlePropertyUsername = gradleProperty("mavenCentralUsername")
            .getValue()
            .isSuccess
        return hasEnvMavenUsername || hasGradlePropertyUsername
    }

    private fun String.isSnapshotVersion(): Boolean {
        if (endsWith("-SNAPSHOT")) return true
        if (contains("SNAPSHOT", ignoreCase = true)) {
            throw GradleException("klibs.project.version.string: snapshot version '$this' must end with -SNAPSHOT")
        }
        return false
    }

    @Suppress("LongMethod")
    override fun apply(target: Project) {
        val canSignPublication = target.canSignPublication()
        val projectInfo = target.requireProjectInfo
        val publishRepositories = target.requirePublishRepositories
        val publishInfo = runCatching { target.requirePublishInfo }.getOrNull()
        if (publishInfo == null) {
            target.logger.warn("PublicationPlugin: No publish info found")
            return
        }
        val isSnapshot = projectInfo.versionString.isSnapshotVersion()
        with(target.plugins) {
            apply("com.vanniktech.maven.publish")
        }
        target.configure<MavenPublishBaseExtension> {
            if (PublishRepository.MavenCentral in publishRepositories) {
                publishToMavenCentral(
                    automaticRelease = true,
                    validateDeployment = DeploymentValidation.VALIDATED
                )
            }
            coordinates(
                groupId = publishInfo.publishGroupId,
                artifactId = target.name,
                version = projectInfo.versionString
            )
            if (canSignPublication) signAllPublications()
            pom {
                this.name.set(publishInfo.libraryName)
                this.description.set(projectInfo.description)
                this.url.set(publishInfo.gitHubUrl)
                licenses {
                    license {
                        this.name.set(publishInfo.license)
                        this.distribution.set("repo")
                        this.url.set("${publishInfo.gitHubUrl}/blob/master/LICENSE.md")
                    }
                }

                developers {
                    projectInfo.developersList.forEach { dev ->
                        developer {
                            id.set(dev.id)
                            name.set(dev.name)
                            email.set(dev.email)
                        }
                    }
                }

                scm {
                    this.connection.set(publishInfo.sshUrl)
                    this.developerConnection.set(publishInfo.sshUrl)
                    this.url.set(publishInfo.gitHubUrl)
                }
            }
        }
        target.configure<PublishingExtension> {
            publishRepositories.filterIsInstance<PublishRepository.Maven>().forEach { repository ->
                val address = repository.snapshotUrl?.takeIf { _ -> isSnapshot } ?: repository.url
                repositories.maven {
                    name = repository.name
                    url = target.uri(address)
                    if (!address.startsWith("file:")) credentials(PasswordCredentials::class)
                }
            }
        }
    }
}
