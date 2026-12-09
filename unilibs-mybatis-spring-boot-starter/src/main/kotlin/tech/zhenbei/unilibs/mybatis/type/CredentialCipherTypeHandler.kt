package tech.zhenbei.unilibs.mybatis.type

import org.apache.ibatis.type.BaseTypeHandler
import org.apache.ibatis.type.JdbcType

import java.sql.CallableStatement
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.SQLException

/**
 * 凭据列 MyBatis TypeHandler：写侧 `encrypt`、读侧 `decrypt`，
 * DO 字段存取均为业务明文，库内为 `v1:` 密文。null 参数经 BaseTypeHandler 直通 setNull，不进加密层。
 *
 * 由 MyBatis 反射实例化（公开无参构造），实现经
 * [tech.zhenbei.unilibs.common.crypto.CredentialCipherHolder.require] 取宿主装配好的
 * [tech.zhenbei.unilibs.common.crypto.CredentialCipher]——本 starter 不绑定任何宿主配置，
 * 装配（bean 构造 + holder 填充）由宿主自动装配负责。
 *
 * 接入三规矩（缺一即静默失效）：
 * ① `@TableName(autoResultMap = true)`——查询侧只有自动 resultMap 才应用字段 typeHandler；
 * ② 凭据字段加 `@TableField(value = "列名", typeHandler = CredentialCipherTypeHandler::class)`；
 * ③ `LambdaUpdateWrapper.set(...)` 必须用四参重载传
 * `"typeHandler=tech.zhenbei.unilibs.mybatis.type.CredentialCipherTypeHandler"`，且禁止对凭据列做等值 WHERE
 * （GCM 随机 IV 下密文不可等值比较）。
 */
class CredentialCipherTypeHandler : BaseTypeHandler<String>() {

    @Throws(SQLException::class)
    override fun setNonNullParameter(ps: PreparedStatement, i: Int, parameter: String, jdbcType: JdbcType?) {
        ps.setString(i, cipher().encrypt(parameter))
    }

    @Throws(SQLException::class)
    override fun getNullableResult(rs: ResultSet, columnName: String): String? {
        return cipher().decrypt(rs.getString(columnName))
    }

    @Throws(SQLException::class)
    override fun getNullableResult(rs: ResultSet, columnIndex: Int): String? {
        return cipher().decrypt(rs.getString(columnIndex))
    }

    @Throws(SQLException::class)
    override fun getNullableResult(cs: CallableStatement, columnIndex: Int): String? {
        return cipher().decrypt(cs.getString(columnIndex))
    }

    private fun cipher(): tech.zhenbei.unilibs.common.crypto.CredentialCipher {
        return tech.zhenbei.unilibs.common.crypto.CredentialCipherHolder.require()
    }
}
