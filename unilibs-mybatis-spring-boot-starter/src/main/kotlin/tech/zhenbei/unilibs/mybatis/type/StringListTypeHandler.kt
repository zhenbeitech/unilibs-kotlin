package tech.zhenbei.unilibs.mybatis.type

import org.apache.ibatis.type.JdbcType
import org.apache.ibatis.type.MappedJdbcTypes
import org.apache.ibatis.type.MappedTypes
import org.apache.ibatis.type.TypeHandler
import java.sql.CallableStatement
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.SQLException

/**
 * List<String> 的类型转换器实现类，对应数据库的 varchar 类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@MappedJdbcTypes(JdbcType.VARCHAR)
@MappedTypes(List::class)
class StringListTypeHandler : TypeHandler<List<String>> {

    companion object {
        private const val COMMA = ","
    }

    @Throws(SQLException::class)
    override fun setParameter(ps: PreparedStatement, i: Int, parameter: List<String>?, jdbcType: JdbcType?) {
        // 设置占位符
        ps.setString(i, parameter?.joinToString(COMMA))
    }

    @Throws(SQLException::class)
    override fun getResult(rs: ResultSet, columnName: String): List<String>? {
        val value = rs.getString(columnName)
        return getResult(value)
    }

    @Throws(SQLException::class)
    override fun getResult(rs: ResultSet, columnIndex: Int): List<String>? {
        val value = rs.getString(columnIndex)
        return getResult(value)
    }

    @Throws(SQLException::class)
    override fun getResult(cs: CallableStatement, columnIndex: Int): List<String>? {
        val value = cs.getString(columnIndex)
        return getResult(value)
    }

    private fun getResult(value: String?): List<String>? {
        if (value.isNullOrBlank()) {
            return null
        }
        return value.split(COMMA).map { it.trim() }.filter { it.isNotEmpty() }
    }
}