package tech.zhenbei.unilibs.common.spring

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean
import org.springframework.boot.env.OriginTrackedMapPropertySource
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.core.io.ClassPathResource
import org.springframework.core.io.Resource
import tech.zhenbei.unilibs.common.exception.UniRuntimeException

/**
 * Spring YAML 配置工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖多个内部工具类（AssistUtils, ObjectUtils, StringUtils）
 * 2. ❌ 异常处理不够优雅，使用AssistUtils.threw
 * 3. ❌ 大量重复代码，方法之间相似度很高
 * 4. ❌ 命名不够清晰（loadYmlConfigAfterFlag是什么意思？）
 * 5. ❌ 使用了过时的Properties.propertyNames()
 * 6. ✅ 改进：减少外部依赖，使用Kotlin内置功能
 * 7. ✅ 改进：更好的异常处理和错误信息
 * 8. ✅ 改进：提取公共逻辑，减少代码重复
 * 9. ✅ 改进：更清晰的方法命名和文档
 * 10. ✅ 改进：使用现代化的集合操作
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object SpringYmlConfigUtils {

    private val log = LoggerFactory.getLogger(SpringYmlConfigUtils::class.java)

    /**
     * 在配置源列表的最前面加载YAML配置文件
     * 
     * @param context Spring应用上下文
     * @param configName 配置文件名
     * @throws UniRuntimeException 配置加载失败
     */
    @JvmStatic
    @Throws(UniRuntimeException::class)
    fun loadYmlConfigFirst(context: ConfigurableApplicationContext, configName: String) {
        context.environment.propertySources.addFirst(createPropertySource(configName))
        log.info("加载配置文件 First: {}", configName)
    }

    /**
     * 在配置源列表的最后面加载YAML配置文件
     * 
     * @param context Spring应用上下文
     * @param configName 配置文件名
     * @throws UniRuntimeException 配置加载失败
     */
    @JvmStatic
    @Throws(UniRuntimeException::class)
    fun loadYmlConfigLast(context: ConfigurableApplicationContext, configName: String) {
        context.environment.propertySources.addLast(createPropertySource(configName))
        log.info("加载配置文件 Last: {}", configName)
    }

    /**
     * 在指定配置源之前加载YAML配置文件
     * 
     * @param context Spring应用上下文
     * @param relativePropertySourceName 相对的配置源名称
     * @param configName 配置文件名
     */
    @JvmStatic
    fun loadYmlConfigBefore(
        context: ConfigurableApplicationContext,
        relativePropertySourceName: String,
        configName: String
    ) {
        context.environment.propertySources.addBefore(relativePropertySourceName, createPropertySource(configName))
        log.info("加载配置文件 Before {}: {}", relativePropertySourceName, configName)
    }

    /**
     * 在指定配置源之后加载YAML配置文件
     * 
     * @param context Spring应用上下文
     * @param relativePropertySourceName 相对的配置源名称
     * @param configName 配置文件名
     */
    @JvmStatic
    fun loadYmlConfigAfter(
        context: ConfigurableApplicationContext,
        relativePropertySourceName: String,
        configName: String
    ) {
        context.environment.propertySources.addAfter(relativePropertySourceName, createPropertySource(configName))
        log.info("加载配置文件 After {}: {}", relativePropertySourceName, configName)
    }

    /**
     * 在配置加载标志之后加载YAML配置文件
     * 
     * @param context Spring应用上下文
     * @param configName 配置文件名
     */
    @JvmStatic
    fun loadYmlConfigAfterFlag(context: ConfigurableApplicationContext, configName: String) {
        val flagName = "configLoadFlag"

        if (!context.environment.propertySources.contains(flagName)) {
            context.environment.propertySources.addLast(
                OriginTrackedMapPropertySource(flagName, emptyMap<String, Any>())
            )
        }

        context.environment.propertySources.addAfter(flagName, createPropertySource(configName))
        log.info("加载配置文件 AfterFlag: {}", configName)
    }

    /**
     * 加载Profile相关的配置文件
     * 
     * @param context Spring应用上下文
     * @param relativePropertySourceName 相对的配置源名称
     * @param profileActives 活跃的Profile列表
     * @return 是否成功加载了Profile配置
     */
    @JvmStatic
    fun loadYmlProfileConfig(
        context: ConfigurableApplicationContext,
        relativePropertySourceName: String,
        vararg profileActives: String
    ): Boolean {
        if (profileActives.isEmpty()) {
            return false
        }

        // 倒序加载，确保最后的profile具有最高优先级
        for (i in profileActives.indices.reversed()) {
            val profileActive = profileActives[i]

            if (profileActive.isNotBlank()) {
                val profileConfigName = getProfileConfigName(relativePropertySourceName, profileActive, "-")

                if (!isConfigExists(profileConfigName)) {
                    log.warn("Profile配置文件不存在: {}", profileConfigName)
                    return false
                }

                loadYmlConfigBefore(context, relativePropertySourceName, profileConfigName)
            }
        }

        return true
    }

    /**
     * 在最后加载基础配置和Profile配置
     * 
     * @param context Spring应用上下文
     * @param configName 基础配置文件名
     * @param profileActive 活跃的Profile
     * @return 是否成功加载了Profile配置
     */
    @JvmStatic
    fun loadYmlAndProfileConfigLast(
        context: ConfigurableApplicationContext,
        configName: String,
        profileActive: String
    ): Boolean {
        loadYmlConfigLast(context, configName)
        return loadYmlProfileConfig(context, configName, profileActive)
    }

    /**
     * 在最后加载基础配置和当前活跃的Profile配置
     * 
     * @param context Spring应用上下文
     * @param configName 基础配置文件名
     * @return 是否成功加载了Profile配置
     */
    @JvmStatic
    fun loadYmlAndProfileConfigLast(context: ConfigurableApplicationContext, configName: String): Boolean {
        loadYmlConfigLast(context, configName)
        val profileActives = context.environment.activeProfiles
        return loadYmlProfileConfig(context, configName, *profileActives)
    }

    /**
     * 在配置标志后加载基础配置和当前活跃的Profile配置
     * 
     * @param context Spring应用上下文
     * @param configName 基础配置文件名
     * @return 是否成功加载了Profile配置
     */
    @JvmStatic
    fun loadYmlAndProfileConfigAfterFlag(context: ConfigurableApplicationContext, configName: String): Boolean {
        loadYmlConfigAfterFlag(context, configName)
        val profileActives = context.environment.activeProfiles
        return loadYmlProfileConfig(context, configName, *profileActives)
    }

    /**
     * 在最前面加载基础配置和Profile配置
     * 
     * @param context Spring应用上下文
     * @param configName 基础配置文件名
     * @param profileActive 活跃的Profile
     * @return 是否成功加载了Profile配置
     */
    @JvmStatic
    fun loadYmlAndProfileConfigFirst(
        context: ConfigurableApplicationContext,
        configName: String,
        profileActive: String
    ): Boolean {
        loadYmlConfigFirst(context, configName)
        return loadYmlProfileConfig(context, configName, profileActive)
    }

    /**
     * 在最前面加载基础配置和当前活跃的Profile配置
     * 
     * @param context Spring应用上下文
     * @param configName 基础配置文件名
     * @return 是否成功加载了Profile配置
     */
    @JvmStatic
    fun loadYmlAndProfileConfigFirst(context: ConfigurableApplicationContext, configName: String): Boolean {
        loadYmlConfigFirst(context, configName)
        val profileActives = context.environment.activeProfiles
        return loadYmlProfileConfig(context, configName, *profileActives)
    }

    /**
     * 创建YAML属性工厂Bean
     * 
     * @param configName 配置文件名
     * @return YAML属性工厂Bean
     * @throws UniRuntimeException 配置加载失败
     */
    @JvmStatic
    @Throws(UniRuntimeException::class)
    fun createYamlPropertiesFactoryBean(configName: String): YamlPropertiesFactoryBean {
        val resource: Array<Resource> = arrayOf(ClassPathResource(configName))

        val yml = YamlPropertiesFactoryBean()
        yml.setResources(*resource)

        if (yml.`object` == null) {
            throw UniRuntimeException("加载配置文件错误: $configName")
        }

        return yml
    }

    /**
     * 创建属性源
     * 
     * @param configName 配置文件名
     * @return 属性源
     * @throws UniRuntimeException 配置加载失败
     */
    @JvmStatic
    @Throws(UniRuntimeException::class)
    fun createPropertySource(configName: String): OriginTrackedMapPropertySource {
        val yml = createYamlPropertiesFactoryBean(configName)
        return OriginTrackedMapPropertySource(configName, yml.`object`!!)
    }

    /**
     * 检查配置文件是否存在
     * 
     * @param configName 配置文件名
     * @return 是否存在
     */
    @JvmStatic
    fun isConfigExists(configName: String): Boolean {
        val resource = ClassPathResource(configName)
        return resource.exists()
    }

    /**
     * 获取Profile配置文件名
     * 
     * @param configName 基础配置文件名
     * @param profileActive 活跃的Profile
     * @param separator 分隔符
     * @return Profile配置文件名
     */
    @JvmStatic
    fun getProfileConfigName(configName: String, profileActive: String, separator: String = "-"): String {
        if (configName.isEmpty()) {
            return configName
        }

        val paths = configName.split("/").toMutableList()
        val fileName = paths.last()
        val nameParts = fileName.split(".").toMutableList()

        if (nameParts.size > 1) {
            // 有扩展名的情况：config.yml -> config-dev.yml
            nameParts[nameParts.size - 2] = "${nameParts[nameParts.size - 2]}$separator$profileActive"
        } else {
            // 没有扩展名的情况：config -> config-dev
            nameParts[0] = "${nameParts[0]}$separator$profileActive"
        }

        paths[paths.size - 1] = nameParts.joinToString(".")
        return paths.joinToString("/")
    }

    /**
     * 加载YAML文件到Map
     * 
     * @param ymlPath YAML文件路径
     * @return 配置映射
     * @throws UniRuntimeException 配置加载失败
     */
    @JvmStatic
    @Throws(UniRuntimeException::class)
    fun loadYmlToMap(ymlPath: String): Map<String, Any> {
        val yml = createYamlPropertiesFactoryBean(ymlPath)
        val properties = yml.`object`!!

        return properties.stringPropertyNames().associateWith { key ->
            properties.getProperty(key) ?: ""
        }
    }
}
