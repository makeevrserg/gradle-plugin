package ru.astrainteractive.gradleplugin.property.model

sealed interface PublishRepository {
    data object MavenCentral : PublishRepository

    data class Maven(
        val name: String,
        val url: String,
        val snapshotUrl: String?
    ) : PublishRepository
}
