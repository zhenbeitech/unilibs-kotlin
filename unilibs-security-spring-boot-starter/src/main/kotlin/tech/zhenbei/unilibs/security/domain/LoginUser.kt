package tech.zhenbei.unilibs.security.domain

import com.fasterxml.jackson.annotation.JsonIgnore

/**
 * 登录用户信息
 */
class LoginUser {
    /** 用户编号 */
    var id: Long? = null

    /** 用户类型（与业务枚举对应） */
    var userType: Int? = null

    /** 租户编号 */
    var tenantId: Long? = null

    /** 授权范围 */
    var scopes: List<String>? = null


    // ========== 上下文 ==========

    @JsonIgnore
    private var context: MutableMap<String, Any>? = null

    fun setContext(key: String, value: Any) {
        if (context == null) context = mutableMapOf()
        context!![key] = value
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> getContext(key: String, type: Class<T>): T? {
        val map = context ?: return null
        val value = map[key] ?: return null
        return try {
            type.cast(value)
        } catch (ex: ClassCastException) {
            null
        }
    }
}
