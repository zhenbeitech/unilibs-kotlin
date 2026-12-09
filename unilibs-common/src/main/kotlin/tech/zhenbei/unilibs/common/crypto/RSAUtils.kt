package tech.zhenbei.unilibs.common.crypto

import org.bouncycastle.asn1.pkcs.PrivateKeyInfo
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.util.io.pem.PemObject
import org.bouncycastle.util.io.pem.PemWriter
import tech.zhenbei.unilibs.common.util.encode.Base64Utils
import tech.zhenbei.unilibs.common.util.string.StringUtils
import java.io.StringWriter
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPrivateKeySpec
import java.security.spec.RSAPublicKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

/**
 * RSA 工具——2026-09-28 自 util.encrypt 包并入。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    "2020 年遗留工具：零消费方、默认 SHA1withRSA、HashMap 装载面；仅为不破坏兼容保留，5.0.0 拟移除。",
    level = DeprecationLevel.WARNING
)
object RSAUtils {

    data class RSA(
        var publicKey: RSAPublicKey? = null,
        var privateKey: RSAPrivateKey? = null,
        var publicKeyString: String? = null,
        var privateKeyString: String? = null,
        var modules: String? = null,
        var publicExponent: String? = null,
        var privateExponent: String? = null
    )

    // 签名算法名称
    private const val RSA_KEY_ALGORITHM = "RSA"

    // 标准签名算法名称
    private const val RSA_SIGNATURE_ALGORITHM = "SHA1withRSA"
    private const val RSA2_SIGNATURE_ALGORITHM = "SHA256withRSA"

    /**
     * 创建 RSA 公私钥
     */
    @JvmStatic
    fun generateRSAKeys(keysize: Int): RSA {
        val keyPairGen = KeyPairGenerator.getInstance(RSA_KEY_ALGORITHM)
        keyPairGen.initialize(keysize)

        // 创建 RSA 密钥对
        val keyPair = keyPairGen.generateKeyPair()
        val publicKey = keyPair.public as RSAPublicKey
        val privateKey = keyPair.private as RSAPrivateKey

        // 转换公私钥字符串
        val publicKeyStr = Base64Utils.encodeToString(publicKey.encoded)
        val publicModulusStr = publicKey.modulus.toString()
        val publicExponentStr = publicKey.publicExponent.toString()
        // private
        val privateKeyStr = Base64Utils.encodeToString(privateKey.encoded)
        val privateModulusStr = privateKey.modulus.toString()
        val privateExponentStr = privateKey.privateExponent.toString()

        // 创建并返回 RSA 对象
        return RSA(
            modules = publicModulusStr, // Modulus 是相同的
            publicKey = publicKey,
            publicKeyString = publicKeyStr,
            publicExponent = publicExponentStr,
            privateKey = privateKey,
            privateKeyString = privateKeyStr,
            privateExponent = privateExponentStr
        )
    }

    @JvmStatic
    fun generateKeys(keysize: Int): HashMap<String, Any> {
        val rsa = generateRSAKeys(keysize)
        val map = HashMap<String, Any>(3)
        map["public"] = rsa.publicKey!!
        map["private"] = rsa.privateKey!!
        return map
    }

    /**
     * 生成 pem 格式的公私钥
     */
    @JvmStatic
    fun generatePem(length: Int): Map<String, String> {
        val kpg = KeyPairGenerator.getInstance(RSA_KEY_ALGORITHM)
        kpg.initialize(length)

        val keyPair = kpg.generateKeyPair()
        val publicKeyStr = Base64Utils.encodeToUrlSafeString(keyPair.public.encoded)
        val privateKeyStr = Base64Utils.encodeToUrlSafeString(keyPair.private.encoded)

        val map = HashMap<String, String>()

        // 生成公钥 PEM 格式
        val pubKeyPem = getPemByPublicKey2(publicKeyStr)
        map["publicKey"] = pubKeyPem

        // 生成私钥 PEM 格式
        val pem = getPemByPrivateKey(privateKeyStr)
        map["privateKey"] = pem

        return map
    }

    /**
     * 根据 modulus, exponent 生成 publicKey
     */
    @JvmStatic
    fun getPublicKeyByME(modulus: String, exponent: String): RSAPublicKey {
        val publicExponentInt = BigInteger(exponent)
        val modulusInt = BigInteger(modulus)

        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        val keySpec = RSAPublicKeySpec(modulusInt, publicExponentInt)

        return keyFactory.generatePublic(keySpec) as RSAPublicKey
    }

    /**
     * 根据 modulus, exponent 生成 privateKey
     */
    @JvmStatic
    fun getPrivateKeyByME(modulus: String, exponent: String): RSAPrivateKey {
        val privateExponentInt = BigInteger(exponent)
        val modulusInt = BigInteger(modulus)

        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        val keySpec = RSAPrivateKeySpec(modulusInt, privateExponentInt)

        return keyFactory.generatePrivate(keySpec) as RSAPrivateKey
    }

    /**
     * 获取解密后的 randomKey
     */
    @JvmStatic
    fun getRandomKeyByPrivateKey(privateKey: PrivateKey, encryptRandomKey: String): String {
        return try {
            val cipher = Cipher.getInstance("RSA")
            cipher.init(Cipher.DECRYPT_MODE, privateKey)

            val randomKeyByte = Base64Utils.decodeFromString(encryptRandomKey)
            val finalRandomKeyByte = cipher.doFinal(randomKeyByte)

            String(finalRandomKeyByte)
        } catch (e: Exception) {
            throw RuntimeException("解密 Random key 失败:${e.message}")
        }
    }

    /**
     * 将 PublicKey 转换成 PEM 格式
     */
    @JvmStatic
    fun getPemByPublicKey(publicKey: String): String {
        val pubBytes = Base64Utils.decodeFromString(publicKey)
        val spkInfo = SubjectPublicKeyInfo.getInstance(pubBytes)
        val primitive = spkInfo.parsePublicKey()
        val publicKeyPKCS1 = primitive.encoded

        val pemObject = PemObject("RSA PUBLIC KEY", publicKeyPKCS1)
        val stringWriter = StringWriter()
        val pemWriter = PemWriter(stringWriter)
        pemWriter.writeObject(pemObject)
        pemWriter.close()

        return stringWriter.toString()
    }

    @JvmStatic
    fun getPemByPublicKey2(publicKey: String): String {
        val stringBuffer = StringBuilder()
        stringBuffer.append("-----BEGIN PUBLIC KEY-----")
        stringBuffer.append("\n")
        stringBuffer.append(formatKey(publicKey.replace("_", "/").replace("-", "+")))
        stringBuffer.append("-----END PUBLIC KEY-----")
        stringBuffer.append("\n")

        return stringBuffer.toString()
    }

    /**
     * 将 PrivateKey 转换成 PEM 格式
     */
    @JvmStatic
    fun getPemByPrivateKey(privateKey: String): String {
        val privateBytes = Base64Utils.decodeFromString(privateKey)
        val pkInfo = PrivateKeyInfo.getInstance(privateBytes)
        val encodable = pkInfo.parsePrivateKey()
        val primitive = encodable.toASN1Primitive()
        val privateKeyPKCS1 = primitive.encoded

        return getPemByPkcs1(privateKeyPKCS1, false)
    }

    /**
     * 将 PKCS 转换成 PEM 格式
     */
    @JvmStatic
    fun getPemByPkcs1(pcks1KeyBytes: ByteArray, isPublic: Boolean): String {
        val type = if (isPublic) "RSA PUBLIC KEY" else "RSA PRIVATE KEY"

        val pemObject = PemObject(type, pcks1KeyBytes)

        val stringWriter = StringWriter()
        val pemWriter = PemWriter(stringWriter)
        pemWriter.writeObject(pemObject)
        pemWriter.close()

        return stringWriter.toString()
    }

    /**
     * 将 PEM 格式转换成 Key （就是去掉开头和结尾的标识）
     */
    @JvmStatic
    fun getKeyByPem(pem: String?): String {
        if (pem == null) {
            return ""
        }

        var result = pem
        if (result.indexOf("KEY-----") > 0) {
            result = result.substring(result.indexOf("KEY-----") + "KEY-----".length)
        }

        if (result.indexOf("-----END") > 0) {
            result = result.substring(0, result.indexOf("-----END"))
        }

        return result.replace("\n", "")
    }

    /**
     * 通过 PEM 转换私钥
     */
    @JvmStatic
    fun getPrivateKeyByPem(privateKeyPem: String): PrivateKey? {
        // Implementation would go here, but returning null for now
        // as the original Java implementation was commented out
        return null
    }

    /**
     * 公钥加密（用于数据加密）
     */
    @JvmStatic
    fun encryptByPublicKey(data: String, publicKey: RSAPublicKey): String {
        val cipher = Cipher.getInstance(RSA_KEY_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        val keyLen = publicKey.modulus.bitLength() / 8
        val datas = splitString(StringUtils.reverse(data), keyLen - 11)
        val mi = StringBuilder()

        for (s in datas) {
            mi.append(bcd2Str(cipher.doFinal(s.toByteArray())))
        }

        return mi.toString()
    }

    /**
     * 公钥加密（用于数据加密）
     */
    @JvmStatic
    fun encryptByPublicKey(data: String, publicKeyStr: String): String {
        // Base64 解码
        val pubKey = Base64Utils.decodeFromString(publicKeyStr)
        // 创建 X509 编码密钥规范
        val x509KeySpec = X509EncodedKeySpec(pubKey)
        // 返回转换指定算法的 KeyFactory 对象
        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        // 根据 X509 编码密钥规范产生公钥对象
        val publicKey = keyFactory.generatePublic(x509KeySpec)
        // 根据转换的名称获取密码对象Cipher（转换的名称：算法/工作模式/填充模式）
        val cipher = Cipher.getInstance(keyFactory.algorithm)
        // 用公钥初始化此 Cipher 对象（加密模式）
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        // 对数据加密
        val encrypt = cipher.doFinal(data.toByteArray())

        // 返回 Base64 编码后的字符串
        return Base64Utils.encodeToString(encrypt)
    }

    /**
     * 私钥加密（用于数据签名）
     */
    @JvmStatic
    fun encryptByPrivateKey(data: String, privateKeyStr: String): String {
        // Base64 解码
        val priKey = Base64Utils.decodeFromString(privateKeyStr)
        // 创建PKCS8编码密钥规范
        val pkcs8KeySpec = PKCS8EncodedKeySpec(priKey)
        // 返回转换指定算法的KeyFactory对象
        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        // 根据PKCS8编码密钥规范产生私钥对象
        val privateKey = keyFactory.generatePrivate(pkcs8KeySpec)
        // 根据转换的名称获取密码对象Cipher（转换的名称：算法/工作模式/填充模式）
        val cipher = Cipher.getInstance(keyFactory.algorithm)
        // 用私钥初始化此Cipher对象（加密模式）
        cipher.init(Cipher.ENCRYPT_MODE, privateKey)
        // 对数据加密
        val encrypt = cipher.doFinal(data.toByteArray())

        // 返回 base64 编码后的字符串
        return Base64Utils.encodeToString(encrypt)
    }

    /**
     * RSA 私钥解密
     */
    @JvmStatic
    fun decryptByPrivateKey(data: String, privateKey: RSAPrivateKey): String {
        val cipher = Cipher.getInstance(RSA_KEY_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, privateKey)

        val keyLen = privateKey.modulus.bitLength() / 8
        val bytes = data.toByteArray()
        val bcd = asciiToBcd(bytes, bytes.size)

        val ming = StringBuilder()
        val bcdArrays = splitArray(bcd, keyLen)

        for (arr in bcdArrays) {
            ming.append(String(cipher.doFinal(arr)))
        }

        return StringUtils.reverse(ming.toString())
    }

    /**
     * RSA 私钥解密
     */
    @JvmStatic
    fun decryptByPrivateKey(data: String, privateKeyStr: String): String {
        // Base64 编码的私钥
        val decodedPrivateKey = Base64Utils.decodeFromString(privateKeyStr)

        // 创建PKCS8编码密钥规范
        val pkcs8KeySpec = PKCS8EncodedKeySpec(decodedPrivateKey)
        // 返回转换指定算法的KeyFactory对象
        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        // 根据 PKCS8 编码密钥规范产生私钥对象
        val rsaPrivateKey = keyFactory.generatePrivate(pkcs8KeySpec) as RSAPrivateKey

        // RSA 解密
        // 根据转换的名称获取密码对象Cipher（转换的名称：算法/工作模式/填充模式）
        val cipher = Cipher.getInstance(keyFactory.algorithm)
        cipher.init(Cipher.DECRYPT_MODE, rsaPrivateKey)
        // 对数据解密
        val decrypt = cipher.doFinal(Base64Utils.decodeFromString(data))

        return String(decrypt)
    }

    /**
     * 公钥解密（用于数据验签）
     */
    @JvmStatic
    fun decryptByPublicKey(data: String, publicKeyStr: String): String {
        // Base64 解码
        val pubKey = Base64Utils.decodeFromString(publicKeyStr)
        // 创建 X509 编码密钥规范
        val x509KeySpec = X509EncodedKeySpec(pubKey)
        // 返回转换指定算法的 KeyFactory 对象
        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        // 根据X509编码密钥规范产生公钥对象
        val publicKey = keyFactory.generatePublic(x509KeySpec)
        // 根据转换的名称获取密码对象 Cipher（转换的名称：算法/工作模式/填充模式）
        val cipher = Cipher.getInstance(keyFactory.algorithm)
        // 用公钥初始化此 Cipher 对象（解密模式）
        cipher.init(Cipher.DECRYPT_MODE, publicKey)
        // 对数据解密
        val decrypt = cipher.doFinal(Base64Utils.decodeFromString(data))

        // 返回字符串
        return String(decrypt)
    }

    /**
     * RSA签名
     */
    @JvmStatic
    fun sign(data: ByteArray, priKey: ByteArray, signType: String): String {
        // 创建 PKCS8 编码密钥规范
        val pkcs8KeySpec = PKCS8EncodedKeySpec(priKey)
        // 返回转换指定算法的 KeyFactory 对象
        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        // 根据PKCS8编码密钥规范产生私钥对象
        val privateKey = keyFactory.generatePrivate(pkcs8KeySpec)
        // 标准签名算法名称 （RSA还是RSA2）
        val algorithm = if (RSA_KEY_ALGORITHM == signType) RSA_SIGNATURE_ALGORITHM else RSA2_SIGNATURE_ALGORITHM
        // 用指定算法产生签名对象Signature
        val signature = Signature.getInstance(algorithm)
        // 用私钥初始化签名对象Signature
        signature.initSign(privateKey)
        // 将待签名的数据传送给签名对象(须在初始化之后)
        signature.update(data)
        // 返回签名结果字节数组
        val sign = signature.sign()

        // 返回Base64编码后的字符串
        return Base64Utils.encodeToString(sign)
    }

    /**
     * RSA校验数字签名
     */
    @JvmStatic
    fun verify(data: ByteArray, sign: ByteArray, pubKey: ByteArray, signType: String): Boolean {
        // 创建 X509 编码密钥规范
        val x509KeySpec = X509EncodedKeySpec(pubKey)
        // 返回转换指定算法的 KeyFactory 对象
        val keyFactory = KeyFactory.getInstance(RSA_KEY_ALGORITHM)
        // 根据X509编码密钥规范产生公钥对象
        val publicKey = keyFactory.generatePublic(x509KeySpec)
        // 标准签名算法名称（RSA还是RSA2）
        val algorithm = if (RSA_KEY_ALGORITHM == signType) RSA_SIGNATURE_ALGORITHM else RSA2_SIGNATURE_ALGORITHM
        // 用指定算法产生签名对象 Signature
        val signature = Signature.getInstance(algorithm)
        // 用公钥初始化签名对象,用于验证签名
        signature.initVerify(publicKey)
        // 更新签名内容
        signature.update(data)

        // 得到验证结果
        return signature.verify(sign)
    }

    @JvmStatic
    fun formatKey(key: String?): String {
        if (key == null) {
            return ""
        }

        val cleanKey = key.replace("\n", "")
        val stringBuffer = StringBuilder()
        val count = (cleanKey.length - 1) / 64 + 1

        for (i in 0 until count) {
            if (i + 1 == count) {
                stringBuffer.append(cleanKey.substring(i * 64))
            } else {
                stringBuffer.append(cleanKey.substring(i * 64, i * 64 + 64))
            }
            stringBuffer.append("\n")
        }

        return stringBuffer.toString()
    }

    @JvmStatic
    fun asciiToBcd(ascii: ByteArray, ascLen: Int): ByteArray {
        val bcd = ByteArray(ascLen / 2)
        var j = 0

        for (i in 0 until (ascLen + 1) / 2) {
            bcd[i] = ascToBcd(ascii[j++])
            bcd[i] = ((if (j >= ascLen) 0 else ascToBcd(ascii[j++]).toInt()) + (bcd[i].toInt() shl 4)).toByte()
        }

        return bcd
    }

    @JvmStatic
    fun ascToBcd(asc: Byte): Byte {
        return when {
            asc >= 48 && asc <= 57 -> (asc - 48).toByte()
            asc >= 65 && asc <= 70 -> (asc - 65 + 10).toByte()
            asc >= 97 && asc <= 102 -> (asc - 97 + 10).toByte()
            else -> (asc - 48).toByte()
        }
    }

    @JvmStatic
    fun bcd2Str(bytes: ByteArray): String {
        val temp = CharArray(bytes.size * 2)

        for (i in bytes.indices) {
            val val1 = ((bytes[i].toInt() and 0xF0) shr 4 and 0x0F).toChar()
            temp[i * 2] = if (val1 > '\t') (val1.code + 65 - 10).toChar() else (val1.code + 48).toChar()
            val val2 = (bytes[i].toInt() and 0x0F).toChar()
            temp[i * 2 + 1] = if (val2 > '\t') (val2.code + 65 - 10).toChar() else (val2.code + 48).toChar()
        }

        return String(temp)
    }

    @JvmStatic
    fun splitString(string: String, len: Int): Array<String> {
        val x = string.length / len
        val y = string.length % len
        val z = if (y != 0) 1 else 0

        val strings = Array(x + z) { "" }

        for (i in 0 until x + z) {
            strings[i] = if (i == x + z - 1 && y != 0) {
                string.substring(i * len, i * len + y)
            } else {
                string.substring(i * len, i * len + len)
            }
        }

        return strings
    }

    @JvmStatic
    fun splitArray(data: ByteArray, len: Int): Array<ByteArray> {
        val x = data.size / len
        val y = data.size % len
        val z = if (y != 0) 1 else 0

        val arrays = Array(x + z) { ByteArray(len) }

        for (i in 0 until x + z) {
            val arr = ByteArray(len)
            if (i == x + z - 1 && y != 0) {
                System.arraycopy(data, i * len, arr, 0, y)
            } else {
                System.arraycopy(data, i * len, arr, 0, len)
            }
            arrays[i] = arr
        }

        return arrays
    }
}
