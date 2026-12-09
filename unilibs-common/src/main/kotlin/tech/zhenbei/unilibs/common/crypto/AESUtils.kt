package tech.zhenbei.unilibs.common.crypto

import org.slf4j.LoggerFactory
import java.security.SecureRandom
import java.util.*
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES 对称加解密工具——**自带钥匙的工具层**（调用方自行持有/传递密钥与密文格式）。
 *
 * 与 [AesGcmCredentialCipher] 的分工：凭据/PII 列等**密钥托管**场景（密钥经装配注入、
 * 版本化信封、首触 fail-fast）用 [AesGcmCredentialCipher]；本类面向调用方完全自管
 * 密钥与格式的一次性用法，密钥质量与存储由调用方负责。
 *
 * 2026-09-28 自 util.encrypt 包并入（原 Java 工具的 Kotlin 重写），同批清理安全债：
 * 移除硬编码默认密钥与 `encrypt(content)=content` 恒等假加密；ECB 降为 @Deprecated
 * （无语义安全，仅存量数据解密兼容，新代码禁用）；推荐一律 [AESMode.GCM]。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object AESUtils {

    private val log = LoggerFactory.getLogger(AESUtils::class.java)

    /**
     * 支持的AES模式
     */
    enum class AESMode(val transformation: String) {
        @Deprecated("ECB 无语义安全（同明文同密文、无完整性），仅存量数据解密兼容，禁止新代码使用")
        ECB("AES/ECB/PKCS5Padding"),
        CBC("AES/CBC/PKCS5Padding"),  // 较安全
        GCM("AES/GCM/NoPadding")      // 推荐，最安全
    }

    // ================================ 现代化的加密方法 ================================

    /**
     * 生成AES密钥
     */
    @JvmStatic
    fun generateKey(keySize: Int = 256): SecretKey {
        require(keySize in listOf(128, 192, 256)) { "AES密钥长度必须是128、192或256位" }

        val keyGenerator = KeyGenerator.getInstance("AES")
        keyGenerator.init(keySize)
        return keyGenerator.generateKey()
    }

    /**
     * 密钥转换为Base64字符串
     */
    @JvmStatic
    fun keyToString(key: SecretKey): String {
        return Base64.getEncoder().encodeToString(key.encoded)
    }

    /**
     * Base64字符串转换为密钥
     */
    @JvmStatic
    fun stringToKey(keyString: String): SecretKey {
        val keyBytes = Base64.getDecoder().decode(keyString)
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * AES加密（推荐使用GCM模式）
     *
     * 注意（存量怪癖）：String 密钥路径**无 KDF**——key 的 UTF-8 字节被直接当 AES 密钥材料，
     * 必须恰为 16/24/32 字节，否则 JCE 报 InvalidKeyException。任意长度口令请先自行
     * 派生（如 SHA-256 截取）或改走 [generateKey] 生成的 SecretKey。
     */
    @JvmStatic
    fun encrypt(content: String, key: String, mode: AESMode = AESMode.GCM): String {
        return encrypt(content, stringToKey(Base64.getEncoder().encodeToString(key.toByteArray())), mode)
    }

    /**
     * AES加密（使用SecretKey）
     */
    @JvmStatic
    fun encrypt(content: String, key: SecretKey, mode: AESMode = AESMode.GCM): String {
        try {
            val cipher = Cipher.getInstance(mode.transformation)

            return when (mode) {
                AESMode.ECB -> {
                    cipher.init(Cipher.ENCRYPT_MODE, key)
                    val encryptedBytes = cipher.doFinal(content.toByteArray(Charsets.UTF_8))
                    Base64.getEncoder().encodeToString(encryptedBytes)
                }

                AESMode.CBC -> {
                    val iv = ByteArray(16)
                    SecureRandom().nextBytes(iv)
                    val ivSpec = IvParameterSpec(iv)
                    cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec)
                    val encryptedBytes = cipher.doFinal(content.toByteArray(Charsets.UTF_8))
                    // 将IV和密文一起返回
                    val combined = iv + encryptedBytes
                    Base64.getEncoder().encodeToString(combined)
                }

                AESMode.GCM -> {
                    val iv = ByteArray(12) // GCM推荐12字节IV
                    SecureRandom().nextBytes(iv)
                    val gcmSpec = GCMParameterSpec(128, iv)
                    cipher.init(Cipher.ENCRYPT_MODE, key, gcmSpec)
                    val encryptedBytes = cipher.doFinal(content.toByteArray(Charsets.UTF_8))
                    // 将IV和密文一起返回
                    val combined = iv + encryptedBytes
                    Base64.getEncoder().encodeToString(combined)
                }
            }
        } catch (e: Exception) {
            log.error("AES加密失败", e)
            throw RuntimeException("AES加密失败: ${e.message}", e)
        }
    }

    /**
     * AES解密（String 密钥路径同 [encrypt] 的无 KDF 限制：key 须为 16/24/32 字节）
     */
    @JvmStatic
    fun decrypt(encryptStr: String?, key: String, mode: AESMode = AESMode.GCM): String? {
        if (encryptStr.isNullOrBlank()) return null
        return decrypt(encryptStr, stringToKey(Base64.getEncoder().encodeToString(key.toByteArray())), mode)
    }

    /**
     * AES解密（使用SecretKey）
     */
    @JvmStatic
    fun decrypt(encryptStr: String?, key: SecretKey, mode: AESMode = AESMode.GCM): String? {
        if (encryptStr.isNullOrBlank()) return null

        try {
            val cipher = Cipher.getInstance(mode.transformation)
            val encryptedData = Base64.getDecoder().decode(encryptStr)

            return when (mode) {
                AESMode.ECB -> {
                    cipher.init(Cipher.DECRYPT_MODE, key)
                    val decryptedBytes = cipher.doFinal(encryptedData)
                    String(decryptedBytes, Charsets.UTF_8)
                }

                AESMode.CBC -> {
                    val iv = encryptedData.sliceArray(0..15)
                    val cipherText = encryptedData.sliceArray(16 until encryptedData.size)
                    val ivSpec = IvParameterSpec(iv)
                    cipher.init(Cipher.DECRYPT_MODE, key, ivSpec)
                    val decryptedBytes = cipher.doFinal(cipherText)
                    String(decryptedBytes, Charsets.UTF_8)
                }

                AESMode.GCM -> {
                    val iv = encryptedData.sliceArray(0..11)
                    val cipherText = encryptedData.sliceArray(12 until encryptedData.size)
                    val gcmSpec = GCMParameterSpec(128, iv)
                    cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec)
                    val decryptedBytes = cipher.doFinal(cipherText)
                    String(decryptedBytes, Charsets.UTF_8)
                }
            }
        } catch (e: Exception) {
            log.error("AES解密失败", e)
            return null
        }
    }

    // ================================ 便利方法 ================================

    /**
     * 快速加密（自动生成密钥）
     */
    @JvmStatic
    fun quickEncrypt(content: String): Pair<String, String> {
        val key = generateKey()
        val encrypted = encrypt(content, key)
        return Pair(encrypted, keyToString(key))
    }

    /**
     * 快速解密
     */
    @JvmStatic
    fun quickDecrypt(encryptStr: String, keyString: String): String? {
        val key = stringToKey(keyString)
        return decrypt(encryptStr, key)
    }

    /**
     * 文件加密（大文件分块处理）
     */
    @JvmStatic
    fun encryptLargeData(data: ByteArray, key: SecretKey, mode: AESMode = AESMode.GCM): ByteArray {
        try {
            val cipher = Cipher.getInstance(mode.transformation)

            return when (mode) {
                AESMode.ECB -> {
                    cipher.init(Cipher.ENCRYPT_MODE, key)
                    cipher.doFinal(data)
                }

                AESMode.CBC -> {
                    val iv = ByteArray(16)
                    SecureRandom().nextBytes(iv)
                    val ivSpec = IvParameterSpec(iv)
                    cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec)
                    val encryptedBytes = cipher.doFinal(data)
                    iv + encryptedBytes
                }

                AESMode.GCM -> {
                    val iv = ByteArray(12)
                    SecureRandom().nextBytes(iv)
                    val gcmSpec = GCMParameterSpec(128, iv)
                    cipher.init(Cipher.ENCRYPT_MODE, key, gcmSpec)
                    val encryptedBytes = cipher.doFinal(data)
                    iv + encryptedBytes
                }
            }
        } catch (e: Exception) {
            log.error("大数据AES加密失败", e)
            throw RuntimeException("大数据AES加密失败: ${e.message}", e)
        }
    }

    /**
     * 文件解密
     */
    @JvmStatic
    fun decryptLargeData(encryptedData: ByteArray, key: SecretKey, mode: AESMode = AESMode.GCM): ByteArray? {
        try {
            val cipher = Cipher.getInstance(mode.transformation)

            return when (mode) {
                AESMode.ECB -> {
                    cipher.init(Cipher.DECRYPT_MODE, key)
                    cipher.doFinal(encryptedData)
                }

                AESMode.CBC -> {
                    val iv = encryptedData.sliceArray(0..15)
                    val cipherText = encryptedData.sliceArray(16 until encryptedData.size)
                    val ivSpec = IvParameterSpec(iv)
                    cipher.init(Cipher.DECRYPT_MODE, key, ivSpec)
                    cipher.doFinal(cipherText)
                }

                AESMode.GCM -> {
                    val iv = encryptedData.sliceArray(0..11)
                    val cipherText = encryptedData.sliceArray(12 until encryptedData.size)
                    val gcmSpec = GCMParameterSpec(128, iv)
                    cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec)
                    cipher.doFinal(cipherText)
                }
            }
        } catch (e: Exception) {
            log.error("大数据AES解密失败", e)
            return null
        }
    }

    /**
     * 验证加密解密是否正常工作
     */
    @JvmStatic
    fun testEncryption(): Boolean {
        return try {
            val testContent = "Hello, AES!"
            val key = generateKey()
            val encrypted = encrypt(testContent, key)
            val decrypted = decrypt(encrypted, key)
            testContent == decrypted
        } catch (e: Exception) {
            log.error("AES测试失败", e)
            false
        }
    }
}
