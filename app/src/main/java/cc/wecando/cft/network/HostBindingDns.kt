
package cc.wecando.cft.network

import okhttp3.Dns
import java.net.InetAddress

class HostBindingDns(private val ipAddress: String) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        return listOf(InetAddress.getByName(ipAddress))
    }
}
