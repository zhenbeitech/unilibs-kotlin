package tech.zhenbei.unilibs.common.util.ip

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IpCidrUtilsTest {

    @Test
    fun `isValid accepts single IPv4`() {
        assertTrue(IpCidrUtils.isValid("192.168.1.1"))
    }

    @Test
    fun `isValid accepts valid CIDR`() {
        assertTrue(IpCidrUtils.isValid("10.0.0.0/8"))
        assertTrue(IpCidrUtils.isValid("192.168.1.0/24"))
    }

    @Test
    fun `isValid accepts IPv6`() {
        assertTrue(IpCidrUtils.isValid("::1"))
        assertTrue(IpCidrUtils.isValid("2001:db8::/32"))
    }

    @Test
    fun `isValid rejects garbage`() {
        assertFalse(IpCidrUtils.isValid("not-an-ip"))
        assertFalse(IpCidrUtils.isValid("999.999.999.999"))
    }

    @Test
    fun `matches single IP exact`() {
        assertTrue(IpCidrUtils.matches("192.168.1.1", "192.168.1.1"))
        assertFalse(IpCidrUtils.matches("192.168.1.1", "192.168.1.2"))
    }

    @Test
    fun `matches within CIDR`() {
        assertTrue(IpCidrUtils.matches("10.0.0.0/8", "10.255.255.255"))
        assertFalse(IpCidrUtils.matches("10.0.0.0/8", "11.0.0.1"))
    }

    @Test
    fun `matches null or blank pattern returns false`() {
        assertFalse(IpCidrUtils.matches(null, "1.2.3.4"))
        assertFalse(IpCidrUtils.matches("", "1.2.3.4"))
    }
}
