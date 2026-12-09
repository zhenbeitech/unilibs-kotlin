package tech.zhenbei.unilibs.common.text

import org.junit.jupiter.api.Test

import org.assertj.core.api.Assertions.assertThat

class PiiMaskTest {

    @Test
    fun maskPhone_keepsFirst3AndLast4OfElevenDigitMobile() {
        assertThat(PiiMask.maskPhone("13812341234")).isEqualTo("138****1234")
    }

    @Test
    fun maskPhone_masksShortStringsEntirely() {
        // 长度 ≤ 3+4：全打星，长度保持，不泄露任何一位
        assertThat(PiiMask.maskPhone("1381234")).isEqualTo("*******")
        assertThat(PiiMask.maskPhone("123")).isEqualTo("***")
    }

    @Test
    fun maskPhone_nullAndEmptyAreSafe() {
        assertThat(PiiMask.maskPhone(null)).isEmpty()
        assertThat(PiiMask.maskPhone("")).isEmpty()
    }

    @Test
    fun maskPhone_handlesNonPhoneDigitStringsBySameRule() {
        // 非 11 位数字串（长串）按同规则保留前 3 后 4
        assertThat(PiiMask.maskPhone("123456789012345")).isEqualTo("123****2345")
    }

    @Test
    fun maskId_keepsFirst4AndLast4() {
        assertThat(PiiMask.maskId("o6_bmjrPTlm6_2sgVt7hMZOPfL2M"))
                .isEqualTo("o6_b****fL2M")
    }

    @Test
    fun maskId_masksShortStringsEntirely() {
        assertThat(PiiMask.maskId("abc")).isEqualTo("***")
        assertThat(PiiMask.maskId("abcdefgh")).isEqualTo("********")
    }

    @Test
    fun maskId_nullAndEmptyAreSafe() {
        assertThat(PiiMask.maskId(null)).isEmpty()
        assertThat(PiiMask.maskId("")).isEmpty()
    }

    @Test
    fun maskPhone_formatRegression_138x8000() {
        // P1.5 掩码格式回归：11 位手机号恒 138****8000 形态
        assertThat(PiiMask.maskPhone("13800008000")).isEqualTo("138****8000")
    }

    @Test
    fun maskPhoneTokens_masksEachCommaSeparatedSegment() {
        assertThat(PiiMask.maskPhoneTokens("13800008000,13911112222"))
                .isEqualTo("138****8000,139****2222")
    }

    @Test
    fun maskPhoneTokens_singleSegmentHasNoTrailingComma() {
        assertThat(PiiMask.maskPhoneTokens("13800008000")).isEqualTo("138****8000")
    }

    @Test
    fun maskPhoneTokens_skipsEmptySegments() {
        // 空段跳过，不产生多余逗号
        assertThat(PiiMask.maskPhoneTokens("13800008000,,13911112222"))
                .isEqualTo("138****8000,139****2222")
        assertThat(PiiMask.maskPhoneTokens(",")).isEmpty()
    }

    @Test
    fun maskPhoneTokens_nullAndEmptyAreSafe() {
        assertThat(PiiMask.maskPhoneTokens(null)).isEmpty()
        assertThat(PiiMask.maskPhoneTokens("")).isEmpty()
    }

    @Test
    fun isMaskedLike_trueWhenContainsStar() {
        assertThat(PiiMask.isMaskedLike("138****8000")).isTrue()
        assertThat(PiiMask.isMaskedLike("*")).isTrue()
    }

    @Test
    fun isMaskedLike_falseForPlainValuesAndNull() {
        assertThat(PiiMask.isMaskedLike("13800008000")).isFalse()
        assertThat(PiiMask.isMaskedLike("")).isFalse()
        assertThat(PiiMask.isMaskedLike(null)).isFalse()
    }

    @Test
    fun maskEmail_keepsOnlyFirstLocalCharacterAndDomain() {
        assertThat(PiiMask.maskEmail("alice@example.com")).isEqualTo("a****@example.com")
        assertThat(PiiMask.maskEmail("a@example.com")).isEqualTo("****@example.com")
        assertThat(PiiMask.maskEmail("ab@sub@example.com")).isEqualTo("a****@example.com")
    }

    @Test
    fun maskEmail_masksValuesWithoutLocalPartOrSeparator() {
        assertThat(PiiMask.maskEmail("invalid")).isEqualTo("****")
        assertThat(PiiMask.maskEmail("@example.com")).isEqualTo("****")
    }

    @Test
    fun maskEmail_nullAndEmptyAreSafe() {
        assertThat(PiiMask.maskEmail(null)).isEmpty()
        assertThat(PiiMask.maskEmail("")).isEmpty()
    }
}
