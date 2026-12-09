package tech.zhenbei.unilibs.wecom.domain.agentback

import com.thoughtworks.xstream.XStream
import com.thoughtworks.xstream.annotations.XStreamAlias
import com.thoughtworks.xstream.annotations.XStreamConverter
import com.thoughtworks.xstream.annotations.XStreamImplicit
import com.thoughtworks.xstream.security.AnyTypePermission
import me.chanjar.weixin.common.util.XmlUtils
import me.chanjar.weixin.common.util.xml.IntegerArrayConverter
import me.chanjar.weixin.common.util.xml.LongArrayConverter
import me.chanjar.weixin.common.util.xml.XStreamCDataConverter
import me.chanjar.weixin.common.util.xml.XStreamInitializer
import me.chanjar.weixin.cp.config.WxCpConfigStorage
import me.chanjar.weixin.cp.util.crypto.WxCpCryptUtil
import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder
import me.chanjar.weixin.cp.util.xml.XStreamTransformer
import org.slf4j.LoggerFactory
import java.io.InputStream
import java.io.Serializable

/**
 * 微信推送过来的消息，也是同步回复给用户的消息，xml格式
 * 相关字段的解释看微信开发者文档：
 * 
 * https://work.weixin.qq.com/api/doc#12973
 * https://work.weixin.qq.com/api/doc#12974
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@XStreamAlias("xml")
data class WecomXmlMessage(
    /**
     * 使用dom4j解析的存放所有xml属性和值的map.
     */
    var allFieldsMap: Map<String, Any>? = null,

    ///////////////////////
    // 以下都是微信推送过来的消息的xml的element所对应的属性
    /// ////////////////////

    @XStreamAlias("AgentID")
    var agentId: Int? = null,

    @XStreamAlias("ToUserName")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var toUserName: String? = null,

    @XStreamAlias("FromUserName")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var fromUserName: String? = null,

    @XStreamAlias("CreateTime")
    var createTime: Long? = null,

    @XStreamAlias("MsgType")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var msgType: String? = null,

    @XStreamAlias("Content")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var content: String? = null,

    @XStreamAlias("MsgId")
    var msgId: Long? = null,

    @XStreamAlias("PicUrl")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var picUrl: String? = null,

    @XStreamAlias("MediaId")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var mediaId: String? = null,

    @XStreamAlias("Format")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var format: String? = null,

    @XStreamAlias("ThumbMediaId")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var thumbMediaId: String? = null,

    @XStreamAlias("Location_X")
    var locationX: Double? = null,

    @XStreamAlias("Location_Y")
    var locationY: Double? = null,

    @XStreamAlias("Scale")
    var scale: Double? = null,

    @XStreamAlias("Label")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var label: String? = null,

    @XStreamAlias("Title")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var title: String? = null,

    @XStreamAlias("Description")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var description: String? = null,

    @XStreamAlias("Url")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var url: String? = null,

    @XStreamAlias("Event")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var event: String? = null,

    @XStreamAlias("EventKey")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var eventKey: String? = null,

    @XStreamAlias("Ticket")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var ticket: String? = null,

    @XStreamAlias("Latitude")
    var latitude: Double? = null,

    @XStreamAlias("Longitude")
    var longitude: Double? = null,

    @XStreamAlias("Precision")
    var precision: Double? = null,

    @XStreamAlias("Recognition")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var recognition: String? = null,

    @XStreamAlias("TaskId")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var taskId: String? = null,

    /**
     * 通讯录变更事件.
     * 请参考常量 me.chanjar.weixin.cp.constant.WxCpConsts.ContactChangeType
     */
    @XStreamAlias("ChangeType")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var changeType: String? = null,

    /**
     * 变更信息的成员UserID.
     */
    @XStreamAlias("UserID")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var userId: String? = null,

    /**
     * 变更信息的外部联系人的userid，注意不是企业成员的帐号.
     */
    @XStreamAlias("ExternalUserID")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var externalUserId: String? = null,

    /**
     * 添加此用户的「联系我」方式配置的state参数，可用于识别添加此用户的渠道.
     */
    @XStreamAlias("State")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var state: String? = null,

    /**
     * 欢迎语code，可用于发送欢迎语.
     */
    @XStreamAlias("WelcomeCode")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var welcomeCode: String? = null,

    /**
     * 新的UserID，变更时推送（userid由系统生成时可更改一次）.
     */
    @XStreamAlias("NewUserID")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var newUserId: String? = null,

    /**
     * 成员名称.
     * 或者部门名称
     */
    @XStreamAlias("Name")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var name: String? = null,

    /**
     * 成员部门列表，变更时推送，仅返回该应用有查看权限的部门id.
     */
    @XStreamAlias("Department")
    @XStreamConverter(value = LongArrayConverter::class)
    var departments: Array<Long>? = null,

    /**
     * 手机号码.
     */
    @XStreamAlias("Mobile")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var phoneNumber: String? = null,

    /**
     * 职位信息。长度为0~64个字节.
     */
    @XStreamAlias("Position")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var position: String? = null,

    /**
     * 群ID.
     */
    @XStreamAlias("ChatId")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var chatId: String? = null,

    /**
     * 性别，1表示男性，2表示女性.
     */
    @XStreamAlias("Gender")
    var gender: Int? = null,

    /**
     * 邮箱.
     */
    @XStreamAlias("Email")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var email: String? = null,

    /**
     * 头像url。注：如果要获取小图将url最后的"/0"改成"/100"即可.
     */
    @XStreamAlias("Avatar")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var avatarUrl: String? = null,

    /**
     * 英文名.
     */
    @XStreamAlias("EnglishName")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var englishName: String? = null,

    /**
     * 上级字段，标识是否为上级。0表示普通成员，1表示上级.
     */
    @XStreamAlias("IsLeader")
    var isLeader: Int? = null,

    /**
     * 表示所在部门是否为上级，0-否，1-是，顺序与Department字段的部门逐一对应.
     */
    @XStreamAlias("IsLeaderInDept")
    @XStreamConverter(value = IntegerArrayConverter::class)
    var isLeaderInDept: Array<Int>? = null,

    /**
     * 座机.
     */
    @XStreamAlias("Telephone")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var telephone: String? = null,

    /**
     * 地址.
     */
    @XStreamAlias("Address")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var address: String? = null,

    /**
     * 扩展属性.
     */
    @XStreamAlias("ExtAttr")
    var extAttrs: ExtAttr = ExtAttr(),

    /**
     * 部门Id.
     */
    @XStreamAlias("Id")
    var id: String? = null,

    /**
     * 父部门id.
     */
    @XStreamAlias("ParentId")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var parentId: String? = null,

    /**
     * 部门排序.
     */
    @XStreamAlias("Order")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var order: String? = null,

    /**
     * 标签Id.
     */
    @XStreamAlias("TagId")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var tagId: String? = null,

    /**
     * 标签中新增的成员userid列表，用逗号分隔.
     */
    @XStreamAlias("AddUserItems")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var addUserItems: String? = null,

    /**
     * 标签中删除的成员userid列表，用逗号分隔.
     */
    @XStreamAlias("DelUserItems")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var delUserItems: String? = null,

    /**
     * 标签中新增的部门id列表，用逗号分隔.
     */
    @XStreamAlias("AddPartyItems")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var addPartyItems: String? = null,

    /**
     * 标签中删除的部门id列表，用逗号分隔.
     */
    @XStreamAlias("DelPartyItems")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var delPartyItems: String? = null,

    ///////////////////////////////////////
    // 群发消息返回的结果
    ///////////////////////////////////////

    /**
     * 多个时间共用字段.
     * 1. 群发的结果.
     * 2. 通讯录变更事件
     * 激活状态：1=已激活 2=已禁用 4=未激活 已激活代表已激活企业微信或已关注微工作台（原企业号）.
     */
    @XStreamAlias("Status")
    @XStreamConverter(value = XStreamCDataConverter::class)
    var status: String? = null,

    /**
     * group_id下粉丝数；或者openid_list中的粉丝数.
     */
    @XStreamAlias("TotalCount")
    var totalCount: Int? = null,

    /**
     * 过滤.
     * （过滤是指特定地区、性别的过滤、用户设置拒收的过滤，用户接收已超4条的过滤）后，准备发送的粉丝数，原则上，filterCount = sentCount + errorCount
     */
    @XStreamAlias("FilterCount")
    var filterCount: Int? = null,

    /**
     * 发送成功的粉丝数.
     */
    @XStreamAlias("SentCount")
    var sentCount: Int? = null,

    /**
     * 发送失败的粉丝数.
     */
    @XStreamAlias("ErrorCount")
    var errorCount: Int? = null,

    @XStreamAlias("ScanCodeInfo")
    var scanCodeInfo: ScanCodeInfo = ScanCodeInfo(),

    @XStreamAlias("SendPicsInfo")
    var sendPicsInfo: SendPicsInfo = SendPicsInfo(),

    @XStreamAlias("SendLocationInfo")
    var sendLocationInfo: SendLocationInfo = SendLocationInfo(),

    @XStreamAlias("ApprovalInfo")
    var approvalInfo: ApprovalInfo = ApprovalInfo()

) : Serializable {

    companion object {
        private const val serialVersionUID = -1042994982179476410L
        private val log = LoggerFactory.getLogger(WecomXmlMessage::class.java)

        /**
         * 从XML字符串解析
         */
        @JvmStatic
        fun fromXml(xml: String): WecomXmlMessage {
            // 修改微信变态的消息内容格式，方便解析
            val processedXml = xml.replace("</PicList><PicList>", "")
            val xmlMessage = configWxCpXmlMessage().fromXML(processedXml) as WecomXmlMessage
            xmlMessage.allFieldsMap = XmlUtils.xml2Map(processedXml)
            return xmlMessage
        }

        /**
         * 从输入流解析
         */
        @JvmStatic
        fun fromXml(inputStream: InputStream): WecomXmlMessage {
            return XStreamTransformer.fromXml(WecomXmlMessage::class.java, inputStream)
        }

        /**
         * 从加密字符串转换
         */
        @JvmStatic
        fun fromEncryptedXml(
            encryptedXml: String,
            wxCpConfigStorage: WxCpConfigStorage,
            timestamp: String,
            nonce: String,
            msgSignature: String
        ): WecomXmlMessage {
            val cryptUtil = WxCpCryptUtil(wxCpConfigStorage)
            val plainText = cryptUtil.decryptXml(msgSignature, timestamp, nonce, encryptedXml)
            log.debug("解密后的原始xml消息内容：{}", plainText)
            return fromXml(plainText)
        }

        /**
         * 配置XStream
         */
        private fun configWxCpXmlMessage(): XStream {
            val xstream = XStreamInitializer.getInstance()
            xstream.addPermission(AnyTypePermission.ANY)
            xstream.processAnnotations(WecomXmlMessage::class.java)
            xstream.processAnnotations(ScanCodeInfo::class.java)
            xstream.processAnnotations(SendPicsInfo::class.java)
            xstream.processAnnotations(SendPicsInfo.Item::class.java)
            xstream.processAnnotations(SendLocationInfo::class.java)
            return xstream
        }
    }

    override fun toString(): String {
        return WxCpGsonBuilder.create().toJson(this)
    }

    /**
     * 扫码信息
     */
    @XStreamAlias("ScanCodeInfo")
    data class ScanCodeInfo(
        /**
         * 扫描类型，一般是qrcode.
         */
        @XStreamAlias("ScanType")
        @XStreamConverter(value = XStreamCDataConverter::class)
        var scanType: String? = null,

        /**
         * 扫描结果，即二维码对应的字符串信息.
         */
        @XStreamAlias("ScanResult")
        @XStreamConverter(value = XStreamCDataConverter::class)
        var scanResult: String? = null
    ) : Serializable {
        companion object {
            private const val serialVersionUID = 7420078330239763395L
        }
    }

    /**
     * 扩展属性
     */
    data class ExtAttr(
        @XStreamImplicit(itemFieldName = "Item")
        val items: MutableList<Item> = mutableListOf()
    ) : Serializable {

        companion object {
            private const val serialVersionUID = -3418685294606228837L
        }

        @XStreamAlias("Item")
        data class Item(
            @XStreamAlias("Name")
            @XStreamConverter(value = XStreamCDataConverter::class)
            var name: String? = null,

            @XStreamAlias("Value")
            @XStreamConverter(value = XStreamCDataConverter::class)
            var value: String? = null
        )
    }

    /**
     * 发送图片信息
     */
    @XStreamAlias("SendPicsInfo")
    data class SendPicsInfo(
        @XStreamAlias("PicList")
        val picList: MutableList<Item> = mutableListOf(),

        @XStreamAlias("Count")
        var count: Long? = null
    ) : Serializable {

        companion object {
            private const val serialVersionUID = -6549728838848064881L
        }

        @XStreamAlias("item")
        data class Item(
            @XStreamAlias("PicMd5Sum")
            @XStreamConverter(value = XStreamCDataConverter::class)
            var picMd5Sum: String? = null
        )
    }

    /**
     * 发送位置信息
     */
    @XStreamAlias("SendLocationInfo")
    data class SendLocationInfo(
        @XStreamAlias("Location_X")
        @XStreamConverter(value = XStreamCDataConverter::class)
        var locationX: String? = null,

        @XStreamAlias("Location_Y")
        @XStreamConverter(value = XStreamCDataConverter::class)
        var locationY: String? = null,

        @XStreamAlias("Scale")
        @XStreamConverter(value = XStreamCDataConverter::class)
        var scale: String? = null,

        @XStreamAlias("Label")
        @XStreamConverter(value = XStreamCDataConverter::class)
        var label: String? = null,

        @XStreamAlias("Poiname")
        @XStreamConverter(value = XStreamCDataConverter::class)
        var poiName: String? = null
    ) : Serializable {
        companion object {
            private const val serialVersionUID = 6319921071637597406L
        }
    }

    /**
     * 审批信息
     */
    @XStreamAlias("ApprovalInfo")
    data class ApprovalInfo(
        /**
         * 审批编号
         */
        @XStreamAlias("SpNo")
        var spNo: String? = null,

        /**
         * 审批申请类型名称（审批模板名称）
         */
        @XStreamAlias("SpName")
        var spName: String? = null,

        /**
         * 申请单状态：1-审批中；2-已通过；3-已驳回；4-已撤销；6-通过后撤销；7-已删除；10-已支付
         */
        @XStreamAlias("SpStatus")
        var spStatus: Int? = null,

        /**
         * 审批模板id。
         */
        @XStreamAlias("TemplateId")
        var templateId: String? = null,

        /**
         * 审批申请提交时间,Unix时间戳
         */
        @XStreamAlias("ApplyTime")
        var applyTime: Int? = null,

        /**
         * 申请人信息
         */
        @XStreamAlias("Applyer")
        var applier: Applier? = null,

        /**
         * 审批申请单变化类型
         */
        @XStreamAlias("StatuChangeEvent")
        var statusChangeEvent: Int? = null
    ) : Serializable {

        companion object {
            private const val serialVersionUID = 8136329462880646091L
        }

        /**
         * 申请人信息
         */
        @XStreamAlias("Applyer")
        data class Applier(
            @XStreamAlias("Applyer")
            var userId: String? = null,

            @XStreamAlias("Party")
            var party: String? = null
        ) : Serializable {
            companion object {
                private const val serialVersionUID = -979255011922209018L
            }
        }
    }
}