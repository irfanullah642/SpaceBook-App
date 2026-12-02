package pk.wantuch.spacebook.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pk.wantuch.spacebook.data.repo.EntitlementsRepositoryImpl
import pk.wantuch.spacebook.data.repo.LibraryRepositoryImpl
import pk.wantuch.spacebook.data.repo.PrefsSessionRepository
import pk.wantuch.spacebook.domain.repository.EntitlementsRepository
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.repository.SessionRepository

/**
 * Where the domain's interfaces get their implementation (the data layer). Screens and use-cases ask for the interface; only this module
 * knows which class answers. Each implementation is a singleton by its own annotation, so every user of it shares one instance (the sync
 * code asks for the implementation itself, to send and merge, and gets the same one).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun library(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds abstract fun session(impl: PrefsSessionRepository): SessionRepository

    @Binds abstract fun entitlements(impl: EntitlementsRepositoryImpl): EntitlementsRepository
}
