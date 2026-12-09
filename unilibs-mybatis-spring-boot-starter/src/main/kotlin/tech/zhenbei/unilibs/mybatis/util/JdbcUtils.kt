package tech.zhenbei.unilibs.mybatis.util

import com.baomidou.mybatisplus.annotation.DbType
import org.springframework.context.ApplicationContext
import org.springframework.context.ApplicationContextAware
import org.springframework.stereotype.Component
import java.sql.DriverManager

/**
 * JDBC 工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object JdbcUtils {

    private var applicationContext: ApplicationContext? = null

    /**
     * Spring上下文持有者
     */
    @Component
    class SpringContextHolder : ApplicationContextAware {
        override fun setApplicationContext(applicationContext: ApplicationContext) {
            JdbcUtils.applicationContext = applicationContext
        }
    }

    /**
     * 判断连接是否正确
     *
     * @param url 数据源连接
     * @param username 账号
     * @param password 密码
     * @return 是否正确
     */
    fun isConnectionOK(url: String, username: String, password: String): Boolean {
        return try {
            DriverManager.getConnection(url, username, password).use { true }
        } catch (ex: Exception) {
            false
        }
    }

    /**
     * 获得 URL 对应的 DB 类型
     *
     * @param url URL
     * @return DB 类型
     */
    fun getDbType(url: String): DbType {
        return com.baomidou.mybatisplus.extension.toolkit.JdbcUtils.getDbType(url)
    }

    /**
     * 通过当前数据库连接获得对应的 DB 类型
     *
     * @return DB 类型
     */
    // fun getDbType(): DbType? {
    //     val context = applicationContext ?: return null
    //
    //     val dataSource = try {
    //         val dynamicRoutingDataSource = context.getBean(DynamicRoutingDataSource::class.java)
    //         dynamicRoutingDataSource.determineDataSource()
    //     } catch (e: NoSuchBeanDefinitionException) {
    //         context.getBean(DataSource::class.java)
    //     }
    //
    //     return try {
    //         dataSource.connection.use { conn ->
    //             DbTypeEnum.find(conn.metaData.databaseProductName)
    //         }
    //     } catch (e: SQLException) {
    //         throw IllegalArgumentException(e.message)
    //     }
    // }

    /**
     * 判断 JDBC 连接是否为 SQLServer 数据库
     *
     * @param url JDBC 连接
     * @return 是否为 SQLServer 数据库
     */
    fun isSQLServer(url: String): Boolean {
        val dbType = getDbType(url)
        return isSQLServer(dbType)
    }

    /**
     * 判断 JDBC 连接是否为 SQLServer 数据库
     *
     * @param dbType DB 类型
     * @return 是否为 SQLServer 数据库
     */
    fun isSQLServer(dbType: DbType?): Boolean {
        return dbType == DbType.SQL_SERVER || dbType == DbType.SQL_SERVER2005
    }
}
