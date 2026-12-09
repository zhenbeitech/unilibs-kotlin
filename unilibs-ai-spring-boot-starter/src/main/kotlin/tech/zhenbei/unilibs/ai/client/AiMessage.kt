package tech.zhenbei.unilibs.ai.client

/**
 * 门面消息（system / user / assistant）。屏蔽 Spring AI 消息类型，Java 消费方友好。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
data class AiMessage(val role: String, val content: String) {

    companion object {

        const val ROLE_SYSTEM: String = "system"
        const val ROLE_USER: String = "user"
        const val ROLE_ASSISTANT: String = "assistant"

        @JvmStatic
        fun system(text: String): AiMessage = AiMessage(ROLE_SYSTEM, text)

        @JvmStatic
        fun user(text: String): AiMessage = AiMessage(ROLE_USER, text)

        @JvmStatic
        fun assistant(text: String): AiMessage = AiMessage(ROLE_ASSISTANT, text)
    }

    init {
        require(role.isNotBlank()) { "role must not be blank" }
        require(content.isNotBlank()) { "content must not be blank" }
    }
}
