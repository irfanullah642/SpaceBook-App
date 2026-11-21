package pk.wantuch.spacebook.ui.practice.testprep

import kotlinx.serialization.Serializable

@Serializable
data class CatalogSubject(
    val id: String,
    val name: String,
    val ur: String = "",
    val emoji: String = "📖"
)

@Serializable
data class CatalogClass(
    val id: String,
    val name: String,
    val subjects: List<CatalogSubject> = emptyList()
)

@Serializable
data class AppCatalogDto(
    val classes: List<CatalogClass> = emptyList()
)
