package tech.zhenbei.unilibs.wecom.service

/**
 * 企业微信用户详情（与原 Java 字段命名一致，便于命名参数构造）
 */
data class WecomUserDetail(
    var userid: String? = null,
    var name: String? = null,
    var department: List<Int> = emptyList(),
    var position: String? = null,
    var mobile: String? = null,
    var gender: String? = null,
    var email: String? = null,
    var avatar: String? = null,
    var status: Int? = null,
    var enable: Int? = null,
    var isLeader: Int? = null,
    var isLeaderInDept: List<Int> = emptyList(),
    var telephone: String? = null,
    var order: List<Int> = emptyList(),
    var extattr: Map<String, Any> = emptyMap()
)