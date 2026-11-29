package io.qzz.xandll.morgo.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.qzz.xandll.morgo.data.datasource.HafasClient
import io.qzz.xandll.morgo.data.datasource.WebUntisClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientCancellationTest {

    @Test
    fun `cancelling a WebUntis call is not reported as a result`() = runTest(timeout = kotlin.time.Duration.parse("30s")) {
        val started = CompletableDeferred<Unit>()
        val engine = MockEngine {
            started.complete(Unit)
            awaitCancellation()
            @Suppress("UNREACHABLE_CODE")
            respond("")
        }
        val client = WebUntisClient(
            HttpClient(engine) {
                install(ContentNegotiation) { json(WebUntisClient.lenientJson) }
            }
        )
        var returned = false
        val job = launch(Dispatchers.Default) {
            client.searchSchools("Beispielschule")
            returned = true
        }
        withContext(Dispatchers.Default) { withTimeout(10_000) { started.await() } }
        job.cancel()
        job.join()
        assertFalse("Abbruch muss ankommen, nicht als Failure zurückgegeben werden", returned)
    }

    @Test
    fun `cancelling a HAFAS call is not reported as a result`() = runTest(timeout = kotlin.time.Duration.parse("30s")) {
        val started = CompletableDeferred<Unit>()
        val engine = MockEngine {
            started.complete(Unit)
            awaitCancellation()
            @Suppress("UNREACHABLE_CODE")
            respond("")
        }
        val client = HafasClient(HttpClient(engine))
        var returned = false
        val job = launch(Dispatchers.Default) {
            client.searchStations("Heimstadt")
            returned = true
        }
        withContext(Dispatchers.Default) { withTimeout(10_000) { started.await() } }
        job.cancel()
        job.join()
        assertFalse(returned)
        assertTrue(job.isCancelled)
    }
}
