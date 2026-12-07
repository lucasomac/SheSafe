package br.com.lucolimac.shesafe.di

import br.com.lucolimac.shesafe.core.domain.event.AppEventBus
import br.com.lucolimac.shesafe.core.domain.event.AppEventBusImpl
import br.com.lucolimac.shesafe.feature.auth.di.authModule
import br.com.lucolimac.shesafe.feature.auth.domain.repository.AuthRepository
import br.com.lucolimac.shesafe.feature.auth.presentation.viewmodel.AuthViewModel
import br.com.lucolimac.shesafe.feature.contacts.di.contactsModule
import br.com.lucolimac.shesafe.feature.contacts.domain.repository.SecureContactRepository
import br.com.lucolimac.shesafe.feature.contacts.presentation.viewmodel.RegisterSecureContactViewModel
import br.com.lucolimac.shesafe.feature.contacts.presentation.viewmodel.SecureContactsViewModel
import br.com.lucolimac.shesafe.feature.helprequests.di.helpRequestsModule
import br.com.lucolimac.shesafe.feature.helprequests.domain.repository.EmergencySmsGateway
import br.com.lucolimac.shesafe.feature.helprequests.domain.repository.HelpRequestRepository
import br.com.lucolimac.shesafe.feature.helprequests.presentation.viewmodel.HelpRequestsViewModel
import br.com.lucolimac.shesafe.feature.home.di.homeModule
import br.com.lucolimac.shesafe.feature.home.presentation.viewmodel.HomeViewModel
import br.com.lucolimac.shesafe.feature.profile.di.profileModule
import br.com.lucolimac.shesafe.feature.profile.domain.repository.ProfilePreferencesRepository
import br.com.lucolimac.shesafe.feature.profile.presentation.viewmodel.ProfileViewModel
import br.com.lucolimac.shesafe.platform.LocationService
import br.com.lucolimac.shesafe.test.fakes.FakeAuthRepository
import br.com.lucolimac.shesafe.test.fakes.FakeEmergencySmsGateway
import br.com.lucolimac.shesafe.test.fakes.FakeHelpRequestRepository
import br.com.lucolimac.shesafe.test.fakes.FakeLocationService
import br.com.lucolimac.shesafe.test.fakes.FakeProfilePreferencesRepository
import br.com.lucolimac.shesafe.test.fakes.FakeSecureContactRepository
import br.com.lucolimac.shesafe.test.junit5.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.get
import org.koin.test.junit5.KoinTestExtension

/**
 * JUnit 5 integration test verifying that all feature Koin modules wire UseCases and ViewModels
 * cleanly when backed by test fakes via `koin-test-junit5` ([KoinTestExtension]).
 */
@ExtendWith(MainDispatcherExtension::class)
@DisplayName("Grafo de injeção de dependência Koin (koin-test-junit5)")
class KoinDependencyGraphTest : KoinTest {

    private val testOverridesModule = module {
        single<AppEventBus> { AppEventBusImpl() }
        single<AuthRepository> { FakeAuthRepository() }
        single<SecureContactRepository> { FakeSecureContactRepository() }
        single<HelpRequestRepository> { FakeHelpRequestRepository() }
        single<EmergencySmsGateway> { FakeEmergencySmsGateway() }
        single<ProfilePreferencesRepository> { FakeProfilePreferencesRepository() }
        single<LocationService> { FakeLocationService() }
    }

    @JvmField
    @RegisterExtension
    val koinTestExtension = KoinTestExtension.create {
        allowOverride(true)
        modules(
            authModule,
            contactsModule,
            helpRequestsModule,
            homeModule,
            profileModule,
            testOverridesModule,
        )
    }

    @Test
    fun `deve resolver todos os ViewModels das features no container Koin`() {
        assertNotNull(get<AuthViewModel>())
        assertNotNull(get<HomeViewModel>())
        assertNotNull(get<SecureContactsViewModel>())
        assertNotNull(get<RegisterSecureContactViewModel>())
        assertNotNull(get<HelpRequestsViewModel>())
        assertNotNull(get<ProfileViewModel>())
    }
}
