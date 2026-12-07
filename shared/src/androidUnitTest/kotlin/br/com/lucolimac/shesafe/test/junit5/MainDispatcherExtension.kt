package br.com.lucolimac.shesafe.test.junit5

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext

/**
 * JUnit 5 Jupiter extension that installs a deterministic [TestDispatcher] as `Dispatchers.Main`
 * before each test execution and resets it afterward.
 *
 * Register declaratively via `@ExtendWith(MainDispatcherExtension::class)` or programmatically via
 * `@RegisterExtension` when a custom [TestDispatcher] instance is required.
 *
 * @property testDispatcher Coroutine [TestDispatcher] installed on `Dispatchers.Main`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherExtension(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : BeforeEachCallback, AfterEachCallback {

    /**
     * Binds [testDispatcher] to `Dispatchers.Main` prior to test execution.
     *
     * @param context Active JUnit Jupiter [ExtensionContext].
     */
    override fun beforeEach(context: ExtensionContext) {
        Dispatchers.setMain(testDispatcher)
    }

    /**
     * Restores `Dispatchers.Main` to its default state after test execution.
     *
     * @param context Active JUnit Jupiter [ExtensionContext].
     */
    override fun afterEach(context: ExtensionContext) {
        Dispatchers.resetMain()
    }
}
