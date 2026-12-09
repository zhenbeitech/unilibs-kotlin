package tech.zhenbei.unilibs.mybatis.type

import org.apache.ibatis.type.JdbcType
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.common.crypto.AesGcmCredentialCipher
import tech.zhenbei.unilibs.common.crypto.CredentialCipherHolder
import java.nio.charset.StandardCharsets
import java.sql.DriverManager

/**
 * 真实 JDBC（H2 内存库）往返：写侧落 `v1:` 密文、读侧还原业务明文、null 双向直通。
 * Holder 装配由测试自备；本 starter 不绑定宿主配置（宿主 autoconfig 负责填充 holder）。
 */
class CredentialCipherTypeHandlerTest {

    private val key32 = "0123456789abcdef0123456789abcdef".toByteArray(StandardCharsets.US_ASCII)

    @BeforeEach
    fun assembleHolder() {
        CredentialCipherHolder.set(AesGcmCredentialCipher(key32))
    }

    private fun newConnection() = DriverManager.getConnection("jdbc:h2:mem:cipher_handler;DB_CLOSE_DELAY=-1")

    @Test
    fun `write encrypts to versioned ciphertext and read decrypts back`() {
        val handler = CredentialCipherTypeHandler()
        newConnection().use { conn ->
            conn.createStatement()
                .use { it.execute("CREATE TABLE t_secret (id int primary key, secret varchar(1024))") }

            conn.prepareStatement("INSERT INTO t_secret (id, secret) VALUES (?, ?)").use { ps ->
                ps.setInt(1, 1)
                handler.setParameter(ps, 2, "s3cr3t", JdbcType.VARCHAR)
                ps.executeUpdate()
            }

            conn.createStatement().use { st ->
                st.executeQuery("SELECT secret FROM t_secret WHERE id = 1").use { rs ->
                    rs.next()
                    val raw = rs.getString("secret")
                    assertTrue(raw.startsWith("v1:"), "库值必须是 v1: 密文，实际：$raw")
                    assertNotEquals("s3cr3t", raw)
                    assertEquals("s3cr3t", handler.getNullableResult(rs, "secret"))
                    assertEquals("s3cr3t", handler.getResult(rs, "secret"))
                }
            }
        }
    }

    @Test
    fun `null parameter bypasses cipher and stores null`() {
        val handler = CredentialCipherTypeHandler()
        newConnection().use { conn ->
            conn.createStatement()
                .use { it.execute("CREATE TABLE t_secret_null (id int primary key, secret varchar(1024))") }

            // BaseTypeHandler：null 参数 + JdbcType.OTHER → ps.setNull，不进加密层（双 null 会抛 TypeException）
            conn.prepareStatement("INSERT INTO t_secret_null (id, secret) VALUES (?, ?)").use { ps ->
                ps.setInt(1, 1)
                handler.setParameter(ps, 2, null, JdbcType.OTHER)
                ps.executeUpdate()
            }

            conn.createStatement().use { st ->
                st.executeQuery("SELECT secret FROM t_secret_null WHERE id = 1").use { rs ->
                    rs.next()
                    assertNull(rs.getString("secret"))
                    assertNull(handler.getNullableResult(rs, "secret"))
                }
            }
        }
    }

    @Test
    fun `read by column index decrypts`() {
        val handler = CredentialCipherTypeHandler()
        newConnection().use { conn ->
            conn.createStatement()
                .use { it.execute("CREATE TABLE t_secret_idx (id int primary key, secret varchar(1024))") }

            conn.prepareStatement("INSERT INTO t_secret_idx (id, secret) VALUES (?, ?)").use { ps ->
                ps.setInt(1, 1)
                handler.setParameter(ps, 2, "按列序取回", JdbcType.VARCHAR)
                ps.executeUpdate()
            }

            conn.createStatement().use { st ->
                st.executeQuery("SELECT id, secret FROM t_secret_idx WHERE id = 1").use { rs ->
                    rs.next()
                    assertEquals("按列序取回", handler.getNullableResult(rs, 2))
                }
            }
        }
    }
}
