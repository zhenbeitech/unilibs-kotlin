package tech.zhenbei.unilibs.common.crypto

/**
 * TypeHandler 由 MyBatis 反射实例化、拿不到 Spring bean，经此静态 holder 中转装配好的实现。
 *
 * 宿主应用的自动装配（启用/停用两态）统一 [set]——模块在 classpath 上则 [require]
 * 永不为空；null 分支只剩「宿主装配缺失」一种理论情形。master key 缺失的报错不在本类抛，
 * 由实现类在首次实际用钥时抛出（消息含宿主注入的配置指引）。
 */
object CredentialCipherHolder {

    @Volatile
    private var instance: CredentialCipher? = null

    @JvmStatic
    fun set(cipher: CredentialCipher) {
        instance = cipher
    }

    @JvmStatic
    fun require(): CredentialCipher {
        return instance ?: throw IllegalStateException("加密层未装配")
    }

    /** 测试隔离用：还原「未装配」状态（internal，公共面不暴露；跨模块测试重置请改走 set 已知实现）。 */
    internal fun clear() {
        instance = null
    }
}
