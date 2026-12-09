package tech.zhenbei.unilibs.security.service

/**
 * Security 框架 Service 接口，定义权限相关的校验操作
 */
interface ISecurityService {

    /**
     * 判断是否有权限
     * @param permission 权限
     * @return 是否
     */
    fun hasPermission(permission: String): Boolean

    /**
     * 判断是否有权限，任意一个即可
     * @param permissions 权限
     * @return 是否
     */
    fun hasAnyPermissions(vararg permissions: String): Boolean

    /**
     * 判断是否有角色（使用的是角色 code）
     * @param role 角色
     * @return 是否
     */
    fun hasRole(role: String): Boolean

    /**
     * 判断是否有角色，任意一个即可
     * @param roles 角色数组
     * @return 是否
     */
    fun hasAnyRoles(vararg roles: String): Boolean

    /**
     * 判断是否有授权
     * @param scope 授权
     * @return 是否
     */
    fun hasScope(scope: String): Boolean

    /**
     * 判断是否有授权范围，任意一个即可
     * @param scope 授权范围数组
     * @return 是否
     */
    fun hasAnyScopes(vararg scope: String): Boolean
}
