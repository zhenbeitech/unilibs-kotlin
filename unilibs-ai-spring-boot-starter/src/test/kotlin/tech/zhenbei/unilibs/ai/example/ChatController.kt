package tech.zhenbei.unilibs.ai.example

import org.springframework.context.annotation.Profile
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

import reactor.core.publisher.Flux

import tech.zhenbei.unilibs.ai.service.ChatService

/** 结构化输出示例靶（Jackson 友好形态） */
class BrainReply {
    var reply: String? = null
    var handoffRequired: Boolean = false
}

/**
 * 门面使用示例（example profile 激活时生效，配合 mock 模式无需 API key）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
@RestController
@Profile("example")
@RequestMapping("/api/ai/chat")
class ChatController(
    private val chatService: ChatService
) {

    @PostMapping("/simple")
    fun simpleChat(@RequestBody body: SimpleChatBody): String =
        chatService.chat(body.message, operation = "example-simple")

    @PostMapping("/stream")
    fun streamChat(@RequestBody body: SimpleChatBody): Flux<String> =
        chatService.streamChat(body.message, operation = "example-stream")

    @PostMapping("/structured")
    fun structuredOutput(@RequestBody body: SimpleChatBody): BrainReply =
        chatService.chatWithStructure(body.message, BrainReply::class.java, operation = "example-structured")

    data class SimpleChatBody(val message: String)
}
