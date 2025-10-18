
package cc.wecando.cft.network

import cc.wecando.cft.model.TestResult
import cc.wecando.cft.model.TestStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

enum class LatencyTestMode { TCP, HTTP }

class SpeedTestRepository {

    private val regionPattern = Pattern.compile("([A-Z]{3})")

    private fun getHttpClient(ip: String, originalHost: String): OkHttpClient {
        // This custom DNS resolver is the key to host binding
        val customDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                // When OkHttp asks for the IP of our target host, we ignore it and return our specific test IP
                return if (hostname == originalHost) {
                    try {
                        listOf(InetAddress.getByName(ip))
                    } catch (e: Exception) {
                        emptyList()
                    }
                } else {
                    // For any other hostname, use the system's default DNS
                    Dns.SYSTEM.lookup(hostname)
                }
            }
        }

        return OkHttpClient.Builder()
            .dns(customDns)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    suspend fun probeRegion(ip: String): String = withContext(Dispatchers.IO) {
        val traceUrl = "https://www.cloudflare.com/cdn-cgi/trace".toHttpUrl()
        val client = getHttpClient(ip, traceUrl.host)
        val request = Request.Builder()
            .url(traceUrl)
            .header("Host", traceUrl.host)
            .header("User-Agent", "Mozilla/5.0")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val cfRay = response.header("cf-ray")
                    if (cfRay != null) {
                        val matcher = regionPattern.matcher(cfRay)
                        if (matcher.find()) {
                            return@withContext matcher.group(1) ?: "N/A"
                        }
                    }
                }
            }
        } catch (e: Exception) {
            println("Region probe failed for $ip: ${e.message}")
        }
        return@withContext "N/A"
    }

    private fun testTcpPing(ip: String, port: Int, timeout: Int = 1000): Long {
        return try {
            val startTime = System.currentTimeMillis()
            val socket = java.net.Socket()
            socket.connect(java.net.InetSocketAddress(ip, port), timeout)
            val duration = System.currentTimeMillis() - startTime
            socket.close()
            duration
        } catch (e: java.net.SocketTimeoutException) {
            -1L // Timeout
        } catch (e: Exception) {
            -1L // Other connection errors
        }
    }

    suspend fun testLatency(ip: String, port: Int, testUrl: String, mode: LatencyTestMode, totalCount: Int = 4): TestResult {
        return when (mode) {
            LatencyTestMode.TCP -> testLatencyTcp(ip, port, totalCount)
            LatencyTestMode.HTTP -> testLatencyHttp(ip, testUrl, totalCount)
        }
    }

    private suspend fun testLatencyTcp(ip: String, port: Int, totalCount: Int = 4): TestResult = withContext(Dispatchers.IO) {
        var successCount = 0
        var totalTime = 0L
        val durations = mutableListOf<Long>()

        repeat(totalCount) {
            val duration = testTcpPing(ip, port, 1000) // Using 1s timeout for each ping
            if (duration != -1L) {
                durations.add(duration)
            }
        }

        successCount = durations.size
        totalTime = durations.sum()

        if (successCount > 0) {
            TestResult(
                ip = ip,
                respondTime = totalTime / successCount,
                packetLossRate = (100 * (totalCount - successCount)) / totalCount,
                latencyStatus = TestStatus.SUCCESS
            )
        } else {
            TestResult(ip = ip, latencyStatus = TestStatus.ERROR, packetLossRate = 100)
        }
    }

    private suspend fun testLatencyHttp(ip: String, testUrl: String, totalCount: Int = 4): TestResult = withContext(Dispatchers.IO) {
        val url = testUrl.toHttpUrl()
        val client = getHttpClient(ip, url.host)
        var successCount = 0
        var totalTime = 0L

        val request = Request.Builder()
            .url(url.newBuilder().addQueryParameter("bytes", "0").build())
            .header("Host", url.host)
            .header("User-Agent", "Mozilla/5.0")
            .cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
            .build()

        repeat(totalCount) {
            val startTime = System.currentTimeMillis()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        successCount++
                        totalTime += (System.currentTimeMillis() - startTime)
                    }
                }
            } catch (e: Exception) {
                // Request failed
                println("Latency test failed for $ip: ${e.message}")
            }
        }

        if (successCount > 0) {
            TestResult(
                ip = ip,
                respondTime = totalTime / successCount,
                packetLossRate = (100 * (totalCount - successCount)) / totalCount,
                latencyStatus = TestStatus.SUCCESS
            )
        } else {
            TestResult(ip = ip, latencyStatus = TestStatus.ERROR, packetLossRate = 100)
        }
    }

    suspend fun testDownloadSpeed(ip: String, testUrl: String, durationSeconds: Int = 10): TestResult = withContext(Dispatchers.IO) {
        val url = testUrl.toHttpUrl()
        val client = getHttpClient(ip, url.host)

        val request = Request.Builder()
            .url(url)
            .header("Host", url.host)
            .header("User-Agent", "Mozilla/5.0")
            .cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
            .build()

        val startTime = System.currentTimeMillis()
        val endTime = startTime + durationSeconds * 1000
        var totalBytesRead = 0L

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body
                    if (body != null) {
                        val source = body.source()
                        val buffer = okio.Buffer()
                        while (System.currentTimeMillis() < endTime) {
                            val readCount = source.read(buffer, 8192L)
                            if (readCount == -1L) break
                            totalBytesRead += readCount
                            buffer.clear()
                        }

                        val actualDuration = (System.currentTimeMillis() - startTime) / 1000.0
                        if (actualDuration > 0 && totalBytesRead > 0) {
                            val speed = (totalBytesRead / (1024.0 * 1024.0)) / actualDuration // MB/s
                            return@withContext TestResult(ip = ip, downloadSpeed = speed, speedStatus = TestStatus.SUCCESS)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            println("Download test failed for $ip: ${e.message}")
        }

        return@withContext TestResult(ip = ip, speedStatus = TestStatus.ERROR)
    }
}
