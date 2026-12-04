package pk.wantuch.spacebook.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pk.wantuch.spacebook.data.Prefs
import pk.wantuch.spacebook.data.offline.OfflineRepositoryImpl
import pk.wantuch.spacebook.data.play.McqBankSourceImpl
import pk.wantuch.spacebook.data.play.PrepBankSourceImpl
import pk.wantuch.spacebook.domain.repository.PrepBankSource
import pk.wantuch.spacebook.data.play.PlayStoreImpl
import pk.wantuch.spacebook.data.offline.SiteStore
import pk.wantuch.spacebook.data.prep.PrepReaderImpl
import pk.wantuch.spacebook.data.reminders.ReminderSchedulerImpl
import pk.wantuch.spacebook.data.repo.AuthRepositoryImpl
import pk.wantuch.spacebook.data.repo.CatalogRepositoryImpl
import pk.wantuch.spacebook.data.repo.EntitlementsRepositoryImpl
import pk.wantuch.spacebook.data.repo.FeedRepositoryImpl
import pk.wantuch.spacebook.data.repo.LibraryRepositoryImpl
import pk.wantuch.spacebook.data.remote.Endpoint
import pk.wantuch.spacebook.data.repo.PrefsSessionRepository
import pk.wantuch.spacebook.data.repo.ReportRepositoryImpl
import pk.wantuch.spacebook.data.repo.SalePlansRepositoryImpl
import pk.wantuch.spacebook.data.repo.SyncRepositoryImpl
import pk.wantuch.spacebook.domain.repository.AuthRepository
import pk.wantuch.spacebook.domain.repository.CatalogRepository
import pk.wantuch.spacebook.domain.repository.EntitlementsRepository
import pk.wantuch.spacebook.domain.repository.FeedRepository
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.repository.McqBankSource
import pk.wantuch.spacebook.domain.repository.OfflineRepository
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.repository.PrepReader
import pk.wantuch.spacebook.domain.repository.ReminderScheduler
import pk.wantuch.spacebook.domain.repository.ReportRepository
import pk.wantuch.spacebook.domain.repository.SalePlansRepository
import pk.wantuch.spacebook.domain.repository.SessionRepository
import pk.wantuch.spacebook.domain.repository.SiteAddress
import pk.wantuch.spacebook.domain.repository.SyncRepository
import pk.wantuch.spacebook.platform.WebSiteServer

/**
 * Where the domain's interfaces get their implementation (the data layer). Screens and use-cases ask for the interface; only this module
 * knows which class answers. The implementations that are singletons say so themselves, so every user of one shares one instance (the sync
 * code asks for the implementation, to send and merge, and gets the same one).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun library(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds abstract fun session(impl: PrefsSessionRepository): SessionRepository

    @Binds abstract fun entitlements(impl: EntitlementsRepositoryImpl): EntitlementsRepository

    @Binds abstract fun preferences(impl: Prefs): PreferencesRepository

    @Binds abstract fun catalog(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds abstract fun auth(impl: AuthRepositoryImpl): AuthRepository

    @Binds abstract fun sync(impl: SyncRepositoryImpl): SyncRepository

    @Binds abstract fun feed(impl: FeedRepositoryImpl): FeedRepository

    @Binds abstract fun offline(impl: OfflineRepositoryImpl): OfflineRepository

    @Binds abstract fun playStore(impl: PlayStoreImpl): PlayStore

    @Binds abstract fun live(impl: pk.wantuch.spacebook.data.repo.LiveRepositoryImpl): pk.wantuch.spacebook.domain.repository.LiveRepository
    @Binds abstract fun league(impl: pk.wantuch.spacebook.data.repo.LeagueRepositoryImpl): pk.wantuch.spacebook.domain.repository.LeagueRepository

    @Binds abstract fun mistakes(impl: pk.wantuch.spacebook.data.play.MistakeStoreImpl): pk.wantuch.spacebook.domain.repository.MistakeStore

    @Binds abstract fun appTuning(impl: pk.wantuch.spacebook.data.config.AppTuningStore): pk.wantuch.spacebook.domain.repository.AppTuningSource

    @Binds abstract fun mcqBanks(impl: McqBankSourceImpl): McqBankSource
    @Binds abstract fun prepBanks(impl: PrepBankSourceImpl): PrepBankSource

    @Binds abstract fun reminders(impl: ReminderSchedulerImpl): ReminderScheduler

    @Binds abstract fun prep(impl: PrepReaderImpl): PrepReader

    @Binds abstract fun salePlans(impl: SalePlansRepositoryImpl): SalePlansRepository

    @Binds abstract fun siteAddress(impl: Endpoint): SiteAddress

    @Binds abstract fun webSite(impl: SiteStore): WebSiteServer

    @Binds abstract fun reports(impl: ReportRepositoryImpl): ReportRepository
}
