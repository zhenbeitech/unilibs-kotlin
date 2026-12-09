package tech.zhenbei.unilibs.common.text

/**
 * Text masking for phone numbers, email addresses and identifiers.
 * Null and empty inputs yield an empty string; short identifiers are fully masked.
 */
class PiiMask private constructor() {

    companion object {

        @JvmStatic
        fun maskPhone(phone: String?): String = mask(phone, 3, 4)

        /** Keeps the first local-part character and the domain; a one-character local part is hidden. */
        @JvmStatic
        fun maskEmail(email: String?): String {
            if (email.isNullOrEmpty()) return ""
            val at = email.lastIndexOf('@')
            if (at < 1) return mask(email, 0, 0)
            return (if (at > 1) email.substring(0, 1) else "") + "****" + email.substring(at)
        }

        @JvmStatic
        fun maskId(id: String?): String = mask(id, 4, 4)

        @JvmStatic
        fun maskPhoneTokens(joined: String?): String {
            if (joined == null || joined.isEmpty()) {
                return ""
            }

            val parts = joined.split(",")
            val masked = StringBuilder()
            var first = true

            for (part in parts) {
                if (part.isEmpty()) {
                    continue
                }
                if (!first) {
                    masked.append(',')
                }
                masked.append(maskPhone(part))
                first = false
            }

            return masked.toString()
        }

        @JvmStatic
        fun isMaskedLike(value: String?): Boolean = value != null && value.contains("*")

        private fun mask(value: String?, head: Int, tail: Int): String {
            if (value == null || value.isEmpty()) {
                return ""
            }
            if (value.length <= head + tail) {
                return "*".repeat(value.length)
            }

            return value.substring(0, head) + "****" + value.substring(value.length - tail)
        }
    }
}
