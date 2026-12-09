package tech.zhenbei.unilibs.common.constant

/**
 * 通用常量信息
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码混合使用了interface和final字段，设计不一致
 * 2. ❌ 部分常量命名不规范（如SUCCESS/FAIL使用字符串而非布尔值）  
 * 3. ❌ 缺少常量分组，所有常量都在一个类中
 * 4. ⚠️  CAPTCHA_EXPIRATION 使用Integer包装类型而非Int
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object StringConstant {

    // 基础字符常量
    const val SPACE = " "
    const val EMPTY = ""
    const val LF = "\n"
    const val CR = "\r"
    const val COMMA = ","
    const val SEPARATOR = "#"

    // 字符集常量
    const val UTF8 = "UTF-8"
    const val GBK = "GBK"

    // 网络协议常量
    const val WWW = "www."
    const val HTTP = "http://"
    const val HTTPS = "https://"

    // 通用状态标识 (⚠️ 建议改为布尔值或枚举)
    const val SUCCESS = "0"
    const val FAIL = "1"

    // 未知标识
    const val UNKNOWN = "unknown"

    // 登录相关常量
    const val LOGIN_SUCCESS = "Success"
    const val LOGOUT = "Logout"
    const val REGISTER = "Register"
    const val LOGIN_FAIL = "Error"

    // 验证码有效期（分钟）- ⚠️ 原代码使用Integer包装类型
    const val CAPTCHA_EXPIRATION = 2

    // JWT 相关常量
    const val TOKEN = "token"
    const val JWT_USERID = "userid"
    const val JWT_AVATAR = "avatar"
    const val JWT_CREATED = "created"
    const val JWT_AUTHORITIES = "authorities"

    // 资源路径常量
    const val RESOURCE_PREFIX = "/profile"

    // 远程调用协议常量
    const val LOOKUP_RMI = "rmi:"
    const val LOOKUP_LDAP = "ldap:"
    const val LOOKUP_LDAPS = "ldaps:"
}
