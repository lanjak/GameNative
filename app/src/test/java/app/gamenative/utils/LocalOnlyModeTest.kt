package app.gamenative.utils

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import app.gamenative.api.GameNativeApi
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalOnlyModeTest {

    private fun prefs(localOnly: Boolean) =
        installFakePrefManager(FakeDataStore(preferencesOf(booleanPreferencesKey("local_only_mode") to localOnly)))

    private fun chainFor(url: String): Pair<Interceptor.Chain, Response> {
        val request = Request.Builder().url(url).build()
        val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK").build()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(any()) } returns response
        return chain to response
    }

    @Test
    fun gameNativeServersAreMatchedButRuntimeDownloadsAreNot() {
        assertTrue(Net.isGameNativeService("https://api.gamenative.app/api/best-config".toHttpUrl()))
        assertTrue(Net.isGameNativeService("https://relay.gamenative.app/v1/report".toHttpUrl()))
        assertTrue(Net.isGameNativeService(GameNativeApi.BASE_URL.toHttpUrl().resolve("/api/x")!!))
        assertFalse(Net.isGameNativeService("https://downloads.gamenative.app/imagefs_bionic.txz".toHttpUrl()))
        assertFalse(Net.isGameNativeService("https://notgamenative.app/".toHttpUrl()))
        assertFalse(Net.isGameNativeService("https://cache1-fra1.steamcontent.com/depot/1/chunk/2".toHttpUrl()))
    }

    @Test
    fun localOnlyModeBlocksGameNativeServers() {
        prefs(localOnly = true).use {
            val (chain, _) = chainFor("https://api.gamenative.app/api/update-check")
            assertThrows(LocalOnlyModeException::class.java) { Net.localOnlyBlock.intercept(chain) }
            verify(exactly = 0) { chain.proceed(any()) }
        }
    }

    @Test
    fun localOnlyModeAllowsRuntimeDownloads() {
        prefs(localOnly = true).use {
            val (chain, response) = chainFor("https://downloads.gamenative.app/imagefs_bionic.txz")
            assertSame(response, Net.localOnlyBlock.intercept(chain))
        }
    }

    @Test
    fun gameNativeServersAreCalledWhenLocalOnlyModeIsOff() {
        prefs(localOnly = false).use {
            val (chain, response) = chainFor("https://api.gamenative.app/api/update-check")
            assertSame(response, Net.localOnlyBlock.intercept(chain))
        }
    }

    @Test
    fun sharedClientRunsTheLocalOnlyBlock() {
        prefs(localOnly = true).use {
            val call = Net.http.newCall(Request.Builder().url("https://api.gamenative.app/api/update-check").build())
            assertThrows(LocalOnlyModeException::class.java) { call.execute() }
        }
    }
}
