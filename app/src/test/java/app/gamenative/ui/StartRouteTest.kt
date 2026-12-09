package app.gamenative.ui

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.test.core.app.ApplicationProvider
import app.gamenative.service.store.StoreGames
import app.gamenative.ui.screen.PluviaScreen
import app.gamenative.utils.FakeDataStore
import app.gamenative.utils.installFakePrefManager
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StartRouteTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        mockkObject(StoreGames)
    }

    @After
    fun tearDown() {
        unmockkObject(StoreGames)
    }

    private fun route(anyAccount: Boolean, loginSkipped: Boolean): String {
        every { StoreGames.anyAccount(any()) } returns anyAccount
        val prefs = FakeDataStore(preferencesOf(booleanPreferencesKey("login_skipped") to loginSkipped))
        return installFakePrefManager(prefs).use { startRoute(context) }
    }

    @Test
    fun noAccountAndLoginNotSkippedOpensLogin() {
        assertEquals(PluviaScreen.LoginUser.route, route(anyAccount = false, loginSkipped = false))
    }

    @Test
    fun skippedLoginOpensLibraryOnLaterStarts() {
        assertEquals(PluviaScreen.Home.route + "?offline=true", route(anyAccount = false, loginSkipped = true))
    }

    @Test
    fun savedStoreAccountOpensLibrary() {
        assertEquals(PluviaScreen.Home.route + "?offline=true", route(anyAccount = true, loginSkipped = false))
    }
}
