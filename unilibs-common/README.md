# unilibs-common

通用工具与基础设施，不依赖 IAM 或宿主业务模块。

## 文本脱敏

`tech.zhenbei.unilibs.common.text.PiiMask` 提供 Java 静态方法与 Kotlin 调用面：

| 方法 | 规则 |
|---|---|
| `maskPhone` | 保留前 3 后 4，中间固定四星；长度不超过 7 时全部打星 |
| `maskId` | 保留前 4 后 4，中间固定四星；长度不超过 8 时全部打星 |
| `maskEmail` | 保留本地部分首字符与域名；单字符本地部分全部隐藏，无有效分隔符时全隐藏 |
| `maskPhoneTokens` | 按逗号拆分，跳过空段，逐段执行手机号脱敏后回拼 |
| `isMaskedLike` | 包含星号即返回 true；仅作掩码形态判定 |

脱敏方法对 null/空串均返回空串；`isMaskedLike(null)` 返回 false。
API 出口如需保留 null，应在调用方显式判空。

同名脱敏工具统一为单一实现；脱敏规则与既有行为保持一致。
