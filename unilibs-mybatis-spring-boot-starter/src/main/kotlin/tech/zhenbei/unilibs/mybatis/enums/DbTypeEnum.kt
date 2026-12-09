package tech.zhenbei.unilibs.mybatis.enums

import com.baomidou.mybatisplus.annotation.DbType

/**
 * 针对 MyBatis Plus 的 DbType 增强，补充更多信息
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class DbTypeEnum(
    /**
     * MyBatis Plus 类型
     */
    val mpDbType: DbType,

    /**
     * 数据库产品名
     */
    val productName: String,

    /**
     * SQL FIND_IN_SET 模板
     */
    val findInSetTemplate: String
) {
    /**
     * H2
     * 注意：H2 不支持 find_in_set 函数
     */
    H2(DbType.H2, "H2", ""),

    /**
     * MySQL
     */
    MY_SQL(DbType.MYSQL, "MySQL", "FIND_IN_SET('#{value}', #{column}) <> 0"),

    /**
     * Oracle
     */
    ORACLE(DbType.ORACLE, "Oracle", "FIND_IN_SET('#{value}', #{column}) <> 0"),

    /**
     * PostgreSQL
     * 华为 openGauss 使用 ProductName 与 PostgreSQL 相同
     */
    POSTGRE_SQL(DbType.POSTGRE_SQL, "PostgreSQL", "POSITION('#{value}' IN #{column}) <> 0"),

    /**
     * SQL Server
     */
    SQL_SERVER(
        DbType.SQL_SERVER,
        "Microsoft SQL Server",
        "CHARINDEX(',' + #{value} + ',', ',' + #{column} + ',') <> 0"
    ),

    /**
     * SQL Server 2005
     */
    SQL_SERVER2005(
        DbType.SQL_SERVER2005,
        "Microsoft SQL Server 2005",
        "CHARINDEX(',' + #{value} + ',', ',' + #{column} + ',') <> 0"
    ),

    /**
     * 达梦
     */
    DM(DbType.DM, "DM DBMS", "FIND_IN_SET('#{value}', #{column}) <> 0"),

    /**
     * 人大金仓
     */
    KINGBASE_ES(DbType.KINGBASE_ES, "KingbaseES", "POSITION('#{value}' IN #{column}) <> 0");

    companion object {
        private val MAP_BY_NAME = values().associateBy { it.productName }
        private val MAP_BY_MP = values().associateBy { it.mpDbType }

        fun find(databaseProductName: String?): DbType? {
            if (databaseProductName.isNullOrBlank()) {
                return null
            }
            return MAP_BY_NAME[databaseProductName]?.mpDbType
        }

        fun getFindInSetTemplate(dbType: DbType): String {
            return MAP_BY_MP[dbType]?.findInSetTemplate
                ?: throw IllegalArgumentException("FIND_IN_SET not supported")
        }
    }
}
