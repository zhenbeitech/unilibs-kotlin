package tech.zhenbei.unilibs.mybatis.config

import com.baomidou.mybatisplus.core.MybatisConfiguration
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean
import org.apache.ibatis.session.SqlSessionFactory
import org.apache.ibatis.type.JdbcType
import org.mybatis.spring.SqlSessionTemplate
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import tech.zhenbei.unilibs.mybatis.handler.DefaultDBFieldHandler
import tech.zhenbei.unilibs.mybatis.interceptor.UniPaginationInnerInterceptor
import tech.zhenbei.unilibs.mybatis.property.MybatisProperties
import javax.sql.DataSource

/**
 * MyBatis 自动配置类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
@EnableConfigurationProperties(MybatisProperties::class)
class MybatisAutoConfiguration(
    private val mybatisProperties: MybatisProperties
) {

    /**
     * 配置 MybatisPlus 分页拦截器
     *
     * @return MybatisPlusInterceptor
     */
    @Bean
    fun mybatisPlusInterceptor(): MybatisPlusInterceptor {
        val interceptor = MybatisPlusInterceptor()

        // 添加逻辑删除注入拦截器
        // val logicDeleteColumnsInjectInnerInterceptor = LogicDeleteColumnsInjectInnerInterceptor()
        // interceptor.addInnerInterceptor(logicDeleteColumnsInjectInnerInterceptor)

        // 添加非法 SQL 拦截器
        // interceptor.addInnerInterceptor(IllegalSQLInnerInterceptor())

        // 配置 BlockAttackInnerInterceptor 拦截器
        // https://baomidou.com/plugins/block-attack/
        interceptor.addInnerInterceptor(BlockAttackInnerInterceptor())

        // 设置分页插件，一缓和二缓遵循 MyBatis 的规则
        // 如果配置多个插件, 切记分页最后添加
        val paginationInterceptor = UniPaginationInnerInterceptor()
        interceptor.addInnerInterceptor(paginationInterceptor)

        return interceptor
    }

    /**
     * 配置 SqlSessionFactory
     *
     * @param dataSource 数据源
     * @return SqlSessionFactory
     */
    @Bean
    fun sqlSessionFactory(dataSource: DataSource): SqlSessionFactory {
        val factory = MybatisSqlSessionFactoryBean()
        factory.setDataSource(dataSource)

        // 设置 MyBatis 配置
        val configuration = MybatisConfiguration()
        configuration.isMapUnderscoreToCamelCase = true
        configuration.isCacheEnabled = false
        configuration.isCallSettersOnNulls = true
        configuration.jdbcTypeForNull = JdbcType.NULL
        factory.configuration = configuration

        // 设置拦截器
        factory.setPlugins(mybatisPlusInterceptor())

        // 设置 Mapper XML 文件位置
        val resolver = PathMatchingResourcePatternResolver()
        factory.setMapperLocations(*resolver.getResources("classpath*:mapper/**/*.xml"))

        return factory.`object`!!
    }

    /**
     * 配置 SqlSessionTemplate
     *
     * @param sqlSessionFactory SqlSessionFactory
     * @return SqlSessionTemplate
     */
    @Bean
    fun sqlSessionTemplate(sqlSessionFactory: SqlSessionFactory): SqlSessionTemplate {
        return SqlSessionTemplate(sqlSessionFactory)
    }

    /**
     * 审计字段自动填充
     *
     * @return DefaultDBFieldHandler
     */
    @Bean
    fun mybatisPlusMetaObjectHandler(): DefaultDBFieldHandler {
        return DefaultDBFieldHandler()
    }
}
