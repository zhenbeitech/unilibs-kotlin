package tech.zhenbei.unilibs.resource.service.aliyun.domain.bo

import jakarta.validation.constraints.NotBlank

/**
 * AliyunVodToken2BO
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
open class AliyunVodToken2BO {

    @NotBlank(message = "不能为空")
    var title: String? = null

    var description: String? = null

    var cateId: Long? = null

    var tags: String? = null

    var userData: String? = null

    var storageLocation: String? = null

    var appId: String? = null
}