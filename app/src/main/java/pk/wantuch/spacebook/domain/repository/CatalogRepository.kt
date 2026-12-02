package pk.wantuch.spacebook.domain.repository

import kotlinx.coroutines.flow.StateFlow
import pk.wantuch.spacebook.domain.model.Catalog

/** The list of classes, subjects and chapters (the catalog). The data layer implements it (data.repo.CatalogRepositoryImpl); screens and use-cases depend on this interface only. */
interface CatalogRepository {
    val catalog: StateFlow<Catalog?>
    suspend fun load()
    suspend fun refresh(): Boolean
}
