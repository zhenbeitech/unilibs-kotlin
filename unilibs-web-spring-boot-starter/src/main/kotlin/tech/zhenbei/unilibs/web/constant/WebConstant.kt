package tech.zhenbei.unilibs.web.constant

/**
 * Web 常量
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object WebConstant {

    /**
     * 防重提交 redis key
     */
    const val REPEAT_SUBMIT_KEY = "repeat_submit:"

    const val HEADER_TENANT_ID = "tenant_id"

    const val REQUEST_ATTRIBUTE_LOGIN_USER_ID = "login_user_id"

    /**
     * 令牌前缀
     */
    const val LOGIN_USER_KEY = "login_user_key"

    const val REQUEST_ATTRIBUTE_LOGIN_USER = "login_user"

    const val REQUEST_ATTRIBUTE_LOGIN_AUTH_ENTITY = "login_auth_entity"
}
