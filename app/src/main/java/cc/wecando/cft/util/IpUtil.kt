

package cc.wecando.cft.util

import cc.wecando.cft.model.TestScale
import java.net.InetAddress
import kotlin.random.Random

object IpUtil {

    fun cidrToIpList(cidr: String, testAll: Boolean = false, scale: TestScale = TestScale.LARGE): List<String> {
        return try {
            val parts = cidr.split("/")
            val baseIp = parts[0]
            val prefix = parts[1].toInt()
            if (prefix < 0 || prefix > 32) return emptyList()

            if (testAll || prefix >= 24) {
                // If testing all, or the block is small, expand everything
                return expandCidr(baseIp, prefix)
            }

            // Smart sampling based on scale
            val ipList = mutableListOf<String>()
            val baseIpLong = ipToLong(baseIp)
            val subnetsToScan = 1L shl (24 - prefix)
            val subnetsToSample = (subnetsToScan / scale.divisor).coerceAtLeast(1L)

            val sampledSubnetIndices = (0 until subnetsToScan).shuffled().take(subnetsToSample.toInt())

            for (i in sampledSubnetIndices) {
                val subnetStartIp = (baseIpLong and (-1L shl (32 - prefix))) + (i shl 8)
                val randomHost = Random.nextInt(0, 256)
                val randomIp = subnetStartIp + randomHost
                ipList.add(longToIp(randomIp))
            }
            ipList
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun expandCidr(ip: String, prefix: Int): List<String> {
        val ipAsLong = ipToLong(ip)
        val mask = -1L shl (32 - prefix)
        val startIp = ipAsLong and mask
        val endIp = startIp or (mask.inv())

        val ipList = mutableListOf<String>()
        for (i in startIp..endIp) {
            ipList.add(longToIp(i))
        }
        return ipList
    }

    private fun ipToLong(ipAddress: String): Long {
        val bytes = InetAddress.getByName(ipAddress).address
        var result = 0L
        for (byte in bytes) {
            result = (result shl 8) or (byte.toLong() and 0xFF)
        }
        return result
    }

    private fun longToIp(ipAsLong: Long): String {
        return String.format(
            "%d.%d.%d.%d",
            (ipAsLong ushr 24) and 0xFF,
            (ipAsLong ushr 16) and 0xFF,
            (ipAsLong ushr 8) and 0xFF,
            ipAsLong and 0xFF
        )
    }
}

