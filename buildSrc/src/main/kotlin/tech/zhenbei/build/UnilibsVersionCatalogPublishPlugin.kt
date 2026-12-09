package tech.zhenbei.build

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.Usage
import org.gradle.api.component.AdhocComponentWithVariants
import org.gradle.api.component.SoftwareComponentFactory
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import javax.inject.Inject

/**
 * 发布家族版本目录（2026-09-23）：把根目录 `gradle/libs.versions.toml` 原样发布为
 * `tech.zhenbei:unilibs-version-catalog` 制品，供拆出的家族仓（unilibs-dsl /
 * unilibs-wecomhook）在 settings 里 `from(...)` 导入，版本号只在主仓维护。
 *
 * <p>为什么不用 `version-catalog` 插件：它按自身模型重新生成 toml（注释与条目会丢）；
 * 为什么不用纯 artifact 发布：POM 推导的变体缺 `category=platform` / `usage=version-catalog`
 * 属性，消费端 `from(坐标)` 匹配不到。adhoc 组件是唯一能同时给出「原文件 + 正确变体属性」
 * 的形态，而 [SoftwareComponentFactory] 只能经插件注入获得——故落成 buildSrc 插件。
 *
 * <p>写法注意：buildSrc 走 kotlin-dsl 插件，Action lambda 一律 receiver 风格（不写参数）。
 *
 * @author zhenbei.tech
 * @since 2026-09-23
 */
class UnilibsVersionCatalogPublishPlugin @Inject constructor(
    private val softwareComponentFactory: SoftwareComponentFactory,
) : Plugin<Project> {

    override fun apply(project: Project) {
        project.plugins.apply("maven-publish")

        val toml = project.rootProject.layout.projectDirectory.file("gradle/libs.versions.toml")

        val elements = project.configurations.create("versionCatalogElements")
        elements.isCanBeConsumed = true
        elements.isCanBeResolved = false
        elements.attributes.attribute(
            Category.CATEGORY_ATTRIBUTE,
            project.objects.named(Category::class.java, "platform"),
        )
        elements.attributes.attribute(
            Usage.USAGE_ATTRIBUTE,
            project.objects.named(Usage::class.java, "version-catalog"),
        )
        elements.outgoing.artifact(toml)

        val component: AdhocComponentWithVariants = softwareComponentFactory.adhoc("versionCatalog")
        component.addVariantsFromConfiguration(elements) { }

        val publishing = project.extensions.getByType(PublishingExtension::class.java)
        publishing.publications.create("versionCatalog", MavenPublication::class.java) {
            from(component)
            artifactId = "unilibs-version-catalog"
            pom {
                name.set("Unilibs - unilibs-version-catalog")
                description.set(
                    "Unilibs family version catalog (libs.versions.toml) - single source of dependency versions for family repos"
                )
                url.set("https://github.com/zhenbeitech/unilibs-kotlin")
                licenses {
                    license {
                        name.set("Apache License 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0")
                    }
                }
                developers {
                    developer {
                        id.set("zhenbei")
                        name.set("Zhenbei Tech")
                        email.set("dev@zhenbei.tech")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/zhenbeitech/unilibs-kotlin.git")
                    developerConnection.set("scm:git:ssh://github.com:zhenbeitech/unilibs-kotlin.git")
                    url.set("https://github.com/zhenbeitech/unilibs-kotlin")
                }
            }
        }
    }
}
