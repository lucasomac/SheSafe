package br.com.lucolimac.shesafe.test.coroutine

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * Multiplatform test base class installing a deterministic [TestDispatcher] as `Dispatchers.Main`
 * before each test and resetting it afterward.
 *
 * Compatible with both the JUnit 5 Platform engine on JVM/Android (`kotlin-test-junit5`) and the
 * Kotlin/Native test runner on iOS targets.
 *
 * @property testDispatcher Coroutine [TestDispatcher] bound to `Dispatchers.Main` during each test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class MainDispatcherTestBase(
    protected val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) {
    /**
     * Installs [testDispatcher] on `Dispatchers.Main` before each test case runs.
     */
    @BeforeTest
    fun setUpMainDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    /**
     * Resets `Dispatchers.Main` to its default state after each test case completes.
     */
    @AfterTest
    fun tearDownMainDispatcher() {
        Dispatchers.resetMain()
    }
}
