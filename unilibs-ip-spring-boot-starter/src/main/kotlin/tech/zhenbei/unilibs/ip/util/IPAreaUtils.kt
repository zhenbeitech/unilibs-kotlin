package tech.zhenbei.unilibs.ip.util

import jakarta.servlet.http.HttpServletRequest
import org.lionsoul.ip2region.xdb.Searcher
import org.lionsoul.ip2region.xdb.Version
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.ip.domain.Area
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * IP 地址解析工具类
 * IP 数据源来自 ip2region.xdb 精简版，基于 [ip2region](https://gitee.com/zhijiantianya/ip2region) 项目
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
object IPAreaUtils {

    private val log = LoggerFactory.getLogger(IPAreaUtils::class.java)

    private const val UNKNOWN = "unknown"
    private const val LOCALHOST_IP = "0:0:0:0:0:0:0:1"
    private const val LOCALHOST_IP1 = "127.0.0.1"

    /**
     * IP 查询器，启动加载到内存中
     */
    private var searcher: Searcher? = null

    init {
        try {
            val startTime = System.currentTimeMillis()
            // ip2region 3.x：Searcher.newWithBuffer 需要指定 Version (IPv4/IPv6)
            // 并接收 LongByteArray 而非 byte[]。
            val inputStream = IPAreaUtils::class.java.classLoader.getResourceAsStream("ip2region.xdb")
            inputStream?.use { stream ->
                val cBuff = Searcher.loadContentFromInputStream(stream)
                searcher = Searcher.newWithBuffer(Version.IPv4, cBuff)
            }
            val endTime = System.currentTimeMillis()
            log.info("启动加载 IPAreaUtils 成功，耗时 ({}) 毫秒", endTime - startTime)
        } catch (e: Exception) {
            log.error("启动加载 IPAreaUtils 失败", e)
        }
    }

    /**
     * 获取 IP 地址
     *
     * @param request HttpServletRequest
     * @return IP地址
     */
    fun getIPAddr(request: HttpServletRequest): String {
        var ip: String? = null

        // X-Forwarded-For：Squid 服务代理
        var ipAddresses = request.getHeader("X-Forwarded-For")

        if (ipAddresses.isNullOrEmpty() || UNKNOWN.equals(ipAddresses, true)) {
            // Proxy-Client-IP：apache 服务代理
            ipAddresses = request.getHeader("Proxy-Client-IP")
        }

        if (ipAddresses.isNullOrEmpty() || UNKNOWN.equals(ipAddresses, true)) {
            // WL-Proxy-Client-IP：weblogic 服务代理
            ipAddresses = request.getHeader("WL-Proxy-Client-IP")
        }

        if (ipAddresses.isNullOrEmpty() || UNKNOWN.equals(ipAddresses, true)) {
            // HTTP_CLIENT_IP：有些代理服务器
            ipAddresses = request.getHeader("HTTP_CLIENT_IP")
        }

        if (ipAddresses.isNullOrEmpty() || UNKNOWN.equals(ipAddresses, true)) {
            // X-Real-IP：nginx服务代理
            ipAddresses = request.getHeader("X-Real-IP")
        }

        // 有些网络通过多层代理，那么获取到的ip就会有多个，一般都是通过逗号（,）分割开来，并且第一个ip为客户端的真实IP
        if (!ipAddresses.isNullOrEmpty()) {
            ip = ipAddresses.split(",")[0]
        }

        // 还是不能获取到，最后再通过 request.getRemoteAddr(); 获取
        if (ip.isNullOrEmpty() || UNKNOWN.equals(ip, true)) {
            ip = request.remoteAddr
        }

        if (ip.isNullOrEmpty() || UNKNOWN.equals(ip, true)) {
            ip = request.remoteAddr

            if (LOCALHOST_IP1.equals(ip, true) || LOCALHOST_IP.equals(ip, true)) {
                try {
                    val iNet = InetAddress.getLocalHost()
                    ip = iNet.hostAddress
                } catch (e: UnknownHostException) {
                    log.error("getClientIp error: {}", e.message)
                }
            }
        }

        if (!ip.isNullOrEmpty() && ip.contains(",")) {
            ip = ip.substring(0, ip.indexOf(","))
        }

        return ip ?: ""
    }

    /**
     * 获取当前 IP
     *
     * @param request HttpServletRequest
     * @return IP地址
     */
    fun getIPByHost(request: HttpServletRequest): String {
        var ipHost = request.getHeader("host") ?: return ""

        // host 有可能获取到 ip + 端口/域名/域名 + 端口
        if (ipHost.contains(":")) {
            ipHost = ipHost.split(":")[0]
        }

        return try {
            val addresses = InetAddress.getByName(ipHost)
            addresses.hostAddress
        } catch (e: UnknownHostException) {
            log.error("getIPByHost error: {}", e.message)
            ""
        }
    }

    /**
     * 查询 IP 对应的地区编号
     *
     * @param ip IP 地址，格式为 127.0.0.1
     * @return 地区id
     */
    fun getAreaId(ip: String): Int? {
        return try {
            searcher?.search(ip.trim())?.toIntOrNull()
        } catch (e: Exception) {
            log.error("查询IP地区编号失败: ip={}", ip, e)
            null
        }
    }

    /**
     * 查询 IP 对应的地区编号
     *
     * 注意：ip2region 3.x 的 Searcher.search 仅接受字符串/字节数组形式的 IP，
     * 不再支持 Long 时间戳入参，这里先将 Long 转为点分 IP 字符串再查询。
     *
     * @param ip IP 地址的整数值
     * @return 地区编号
     */
    fun getAreaId(ip: Long): Int? {
        return getAreaId(longToIp(ip))
    }

    /**
     * 将 IPv4 整数值转为点分字符串
     */
    private fun longToIp(ip: Long): String {
        return "${(ip shr 24) and 0xFF}.${(ip shr 16) and 0xFF}.${(ip shr 8) and 0xFF}.${ip and 0xFF}"
    }

    /**
     * 查询 IP 对应的地区
     *
     * @param ip IP 地址，格式为 127.0.0.1
     * @return 地区
     */
    fun getArea(ip: String): Area? {
        val areaId = getAreaId(ip)
        return areaId?.let { AreaUtils.getArea(it) }
    }

    /**
     * 查询 IP 对应的地区
     *
     * @param ip IP 地址的时间戳，格式参考 [Searcher.checkIP] 的返回
     * @return 地区
     */
    fun getArea(ip: Long): Area? {
        val areaId = getAreaId(ip)
        return areaId?.let { AreaUtils.getArea(it) }
    }
}
