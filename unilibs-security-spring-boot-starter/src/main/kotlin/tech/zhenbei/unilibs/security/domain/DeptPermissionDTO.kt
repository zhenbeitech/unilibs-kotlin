package tech.zhenbei.unilibs.security.domain

/**
 * 部门的数据权限 DTO（Kotlin 等价版）
 */
data class DeptPermissionDTO(

    /** 是否可查看全部数据 */
    var all: Boolean? = null,

    /** 是否可查看自己的数据 */
    var self: Boolean? = null,

    /** 可查看的部门编号数组 */
    var deptIds: Set<Long>? = null
)
