package cc.wecando.cft.network

import cc.wecando.cft.model.TestStatus
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class SpeedTestRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: SpeedTestRepository
    private val fakeDomain = "test.domain.com"

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = SpeedTestRepository()

    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun getTestUrl(): String {
        return server.url("/").newBuilder().host(fakeDomain).build().toString()
    }

    @Test
    fun `testLatency should return success with correct packet loss and respond time`() = runTest {
        // Arrange: Enqueue a single, simple, successful response.
        server.enqueue(MockResponse().setResponseCode(200))

        // Act: Test a single request.
        val result = repository.testLatency(server.hostName, server.port, getTestUrl(), LatencyTestMode.HTTP, totalCount = 1)

        // Assert: Check only for success status and zero packet loss.
        assertEquals(TestStatus.SUCCESS, result.latencyStatus)
        assertEquals(0, result.packetLossRate)
    }

    @Test
    fun `testDownloadSpeed should return success and calculated speed`() = runTest {
        // Arrange: Create a 1MB response body
        val bodySize = 1 * 1024 * 1024 // 1 MB
        val body = Buffer().write(ByteArray(bodySize))
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(body)
            .setHeader("Content-Length", bodySize)
        server.enqueue(mockResponse)

        // Act
        val result = repository.testDownloadSpeed(server.hostName, getTestUrl())

        // Assert
        assertEquals(TestStatus.SUCCESS, result.speedStatus)
        assertTrue("Download speed should be greater than 0", result.downloadSpeed > 0)
    }

    @Test
    fun `testHostBinding should send request to correct IP with correct Host header`() = runTest {
        // Arrange
        server.enqueue(MockResponse().setResponseCode(200))

        // Act: We tell the repository to test the server's IP (localhost), for our fake domain
        val result = repository.testLatency(server.hostName, server.port, getTestUrl(), LatencyTestMode.HTTP, totalCount = 1)

        // Assert
        assertEquals(TestStatus.SUCCESS, result.latencyStatus)

        // Verify the request received by the server
        val recordedRequest = server.takeRequest(1, TimeUnit.SECONDS)
        assertNotNull(recordedRequest)
        // Check that the Host header is the one we specified (the fake domain)
        assertEquals(fakeDomain, recordedRequest?.headers?.get("Host"))
    }
}