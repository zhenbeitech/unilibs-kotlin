package tech.zhenbei.unilibs.wecom.domain.externalcontact.req

/**
 * WecomPageBaseReq
 *
 * 分页基础请求
 */
open class WecomPageBaseReq {
    var limit: Int? = null
    var cursor: String? = null
}