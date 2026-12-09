package tech.zhenbei.unilibs.wecom.domain

import me.chanjar.weixin.cp.bean.external.msg.Image
import me.chanjar.weixin.cp.bean.external.msg.Link
import me.chanjar.weixin.cp.bean.external.msg.MiniProgram
import me.chanjar.weixin.cp.bean.external.msg.Text
import java.io.Serializable

/**
 * 企业微信消息
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class WecomMessageBO(
    var text: Text? = null,
    var image: Image? = null,
    var link: Link? = null,
    var miniprogram: MiniProgram? = null
) : Serializable