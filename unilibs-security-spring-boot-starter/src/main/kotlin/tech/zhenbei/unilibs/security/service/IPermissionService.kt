package tech.zhenbei.unilibs.security.service

import tech.zhenbei.unilibs.security.domain.DeptPermissionDTO

/**
 * 权限 API 接口
 */
interface IPermissionService {

    /**
     * 获得拥有多个角色的用户编号集合
     * @param roleIds 角色编号集合
     * @return 用户编号集合
     */
    fun getUserRoleIdListByRoleIds(roleIds: Collection<Long>): Set<Long>

    /**
     * 判断是否有权限，任意一个即可
     * @param userId 用户编号
     * @param permissions 权限
     * @return 是否
     */
    fun hasAnyPermissions(userId: Long, vararg permissions: String): Boolean

    /**
     * 判断是否有角色，任意一个即可
     * @param userId 用户编号
     * @param roles 角色数组
     * @return 是否
     */
    fun hasAnyRoles(userId: Long, vararg roles: String): Boolean

    /**
     * 获得登陆用户的部门数据权限
     * @param userId 用户编号
     * @return 部门数据权限
     */
    fun getDeptDataPermission(userId: Long): DeptPermissionDTO
}
