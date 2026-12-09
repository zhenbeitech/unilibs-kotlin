package tech.zhenbei.unilibs.wecom.constant

/**
 * ApiPathConstant
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object WecomApiConstant {

    const val BASE_URL: String = "https://qyapi.weixin.qq.com"

    // 会话留存API 地址
    const val GET_PERMIT_USER_LIST: String = "$BASE_URL/cgi-bin/msgaudit/get_permit_user_list"
    const val CHECK_SINGLE_AGREE: String = "$BASE_URL/cgi-bin/msgaudit/check_single_agree?access_token="

    // 客户联系-消息推送-获取企业群发记录
    const val GET_GROUPMSG_TASK: String = "/cgi-bin/externalcontact/get_groupmsg_task"
    const val GET_GROUPMSG_SEND_RESULT: String = "/cgi-bin/externalcontact/get_groupmsg_send_result"

    // 修改客户备注信息
    const val UPDATE_REMARK: String = "/cgi-bin/externalcontact/remark"

    // 第三方应用根据电话查询userid
    const val GET_USERID_BY_MOBILE: String = "https://qyapi.weixin.qq.com/cgi-bin/user/getuserid?access_token="

    // 第三方根据userID查询用户信息
    const val GET_USER_BY_ID: String = "https://qyapi.weixin.qq.com/cgi-bin/user/get"

    // 根据userid查询对应的外部联系人信息
    const val GET_USER_LINKMAN_USERID: String =
        "https://qyapi.weixin.qq.com/cgi-bin/externalcontact/batch/get_by_user?access_token="

    // 获取客户信息
    const val GET_CUSTOMER_MESSAGE: String = "https://qyapi.weixin.qq.com/cgi-bin/externalcontact/get"

    // 第三方获取用户信息
    const val GET_USER_INFO_3RD: String = "https://qyapi.weixin.qq.com/cgi-bin/service/getuserinfo3rd"

    // 获取签名
    const val GET_TICKET_SING: String = "https://qyapi.weixin.qq.com/cgi-bin/ticket/get"

    // 消息推送接口
    const val PUSH_MESSAGE: String = "https://qyapi.weixin.qq.com/cgi-bin/message/send?access_token="

    // 获取打开会话框 code
    const val GET_LAUNCH_CODE: String = "https://qyapi.weixin.qq.com/cgi-bin/get_launch_code?access_token="
}
