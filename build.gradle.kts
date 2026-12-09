import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

// -----------------------------------------------------------------------------
// 根工程统一元信息
// -----------------------------------------------------------------------------
// 所有子模块都继承这里的 group / version，避免每个模块各自维护一份。
// 这样发布到 Maven 仓库时，坐标会保持一致。
group = "tech.zhenbei"
version = libs.versions.unilibs.get()

// -----------------------------------------------------------------------------
// Java 版本策略
// -----------------------------------------------------------------------------
// targetJavaVersion：最终产物兼容到哪个 JVM 版本。
// toolchainJavaVersion：实际使用哪个 JDK 来编译。
// 当前策略是：
// - 用 JDK 25 编译
// - 生成可运行在 JDK 21+ 上的字节码
// 这两个值同时被 subprojects{} 的库约定和下面的调试任务读取。
val targetJavaVersion = libs.versions.javaversion.get().toInt()
val toolchainJavaVersion = libs.versions.javaToolchain.get().toInt()

// -----------------------------------------------------------------------------
// Maven 本地仓库策略
// -----------------------------------------------------------------------------
// useMavenLocal：控制“依赖解析时”是否把 Maven 本地仓库加入 repositories。
// 这里故意不默认打开，避免开发机本地缓存污染依赖解析结果。
val useMavenLocal = providers.gradleProperty("useMavenLocal")
    .map(String::toBoolean)
    .getOrElse(false)

// 按以下优先级确定 Maven 本地仓库路径：
// 1. gradle.properties 中的 maven.repo.local
// 2. 环境变量 MAVEN_USER_HOME/repository
// 3. JVM system property: maven.repo.local
// 4. 默认 ~/.m2/repository
// 这样既兼容你原来的使用习惯，也能让 publishToMavenLocal 使用同一条路径。
val configuredMavenRepoLocal = providers.gradleProperty("maven.repo.local").orNull
val configuredMavenUserHome = providers.environmentVariable("MAVEN_USER_HOME").orNull
val defaultMavenLocalRepo = "${System.getProperty("user.home")}/.m2/repository"
val effectiveMavenLocalRepo = configuredMavenRepoLocal
    ?: configuredMavenUserHome?.let { "$it/repository" }
    ?: System.getProperty("maven.repo.local")
    ?: defaultMavenLocalRepo

// publishToMavenLocal 实际读取的是 JVM system property，
// 所以在构建初始化阶段统一写回，确保发布路径与上面的计算结果一致。
System.setProperty("maven.repo.local", effectiveMavenLocalRepo)

// -----------------------------------------------------------------------------
// 插件版本声明
// -----------------------------------------------------------------------------
// 根工程这里只负责“声明版本”，不直接应用插件。
// 子模块用 kotlin("jvm") / kotlin("plugin.spring") / kotlin("plugin.jpa")
// / `java-library` / `java-platform` / `maven-publish` 等不带 version 引用，
// 自动继承这里 apply false 声明的版本。
plugins {
    `maven-publish`
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.dokka) apply false
}

// -----------------------------------------------------------------------------
// 版本目录发布（2026-09-23）：家族版本的单一源
// -----------------------------------------------------------------------------
// 拆出 unilibs-dsl / unilibs-wehook 后，gradle/libs.versions.toml 各持一份会变成三份拷贝。
// 本仓作为家族主仓，把根目录这份 toml 原样发布为 unilibs-version-catalog 制品，拆出仓在
// settings.gradle.kts 里 from("tech.zhenbei:unilibs-version-catalog:<版本>") 导入，版本号从此
// 只在本文件维护。家族升版本流程：本仓改 unilibs 键 → 发布（BOM + 目录）→ 拆出仓改 settings
// 里目录版本一行。
//
// 传输层（adhoc 组件 + version-catalog 变体属性）实现在 buildSrc 插件里——
// SoftwareComponentFactory 只能经插件注入，脚本层拿不到。见
// buildSrc/src/main/kotlin/tech/zhenbei/build/UnilibsVersionCatalogPublishPlugin.kt。
apply<tech.zhenbei.build.UnilibsVersionCatalogPublishPlugin>()

// -----------------------------------------------------------------------------
// 仓库配置
// -----------------------------------------------------------------------------
// 这里仍然使用 project-level repositories，而不是挪到 settings.gradle.kts。
// 原因是你当前希望：
// - 保持根脚本可读
// - 避免把更多逻辑拆到别的文件
// - 同时兼容 useMavenLocal 与自定义 maven.repo.local
//
// 目前只保留：
// - 可选的 Maven Local
// - Maven Central
// - Spring Milestone
// 没有继续保留 Spring Snapshot，因为当前版本表里并没有实际使用 SNAPSHOT 依赖。
fun Project.configureRepositories() {
    repositories {
        // 只有显式打开 useMavenLocal 时，才参与依赖解析。
        if (useMavenLocal) {
            maven {
                name = "configuredMavenLocal"
                url = uri(effectiveMavenLocalRepo)
            }
        }

        // 主仓库：绝大多数正式依赖都从这里解析。
        mavenCentral()

        // Spring 4.x / AI 等里程碑版本需要这个仓库。
        maven {
            name = "springMilestone"
            url = uri("https://repo.spring.io/milestone")
        }
    }
}

// -----------------------------------------------------------------------------
// allprojects：只保留最基础、最稳定、所有模块都需要的配置
// -----------------------------------------------------------------------------
// 这里只做三件事：
// - 继承 group
// - 继承 version
// - 配置依赖仓库
// 不在这里堆太多构建逻辑，避免根脚本越来越难理解。
allprojects {
    group = rootProject.group
    version = rootProject.version
    configureRepositories()
}

// -----------------------------------------------------------------------------
// subprojects：统一构建约定（原生写法，替代原 convention plugin）
// -----------------------------------------------------------------------------
// 所有子模块共享：Java/Kotlin toolchain、编译参数、BOM 对齐、测试基线、Maven 发布 + POM。
// 子模块只需声明自己用哪些插件（kotlin/java-library/java-platform）+ 具体依赖，其余自动继承。
// BOM 模块（unilibs-dependencies）用 java-platform，走单独分支发布 javaPlatform 组件。
subprojects {
    // ---- Maven 发布 + POM 元数据（所有模块都要发布）----
    plugins.withId("maven-publish") {
        extensions.configure<PublishingExtension> {
            publications {
                // java-platform 模块发 javaPlatform 组件；其余发 java 组件
                val component = if (plugins.hasPlugin("java-platform")) {
                    components.getByName("javaPlatform")
                } else {
                    components.getByName("java")
                }
                create("maven", MavenPublication::class.java) {
                    from(component)
                    pom {
                        name.set("Unilibs - ${project.name}")
                        description.set(project.description?.takeIf(String::isNotBlank) ?: "Unilibs Library Module")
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
    }

    // ---- 库模块约定（java-library，不含 BOM 模块）----
    plugins.withId("java-library") {
        // Java toolchain + 目标版本
        extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
            toolchain.languageVersion.set(JavaLanguageVersion.of(toolchainJavaVersion))
            withSourcesJar()
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(targetJavaVersion)
            options.compilerArgs.add("-parameters")
        }
        tasks.withType<AbstractArchiveTask>().configureEach {
            isPreserveFileTimestamps = false
            isReproducibleFileOrder = true
        }

        // unilibs BOM（本项目内部引用，让库模块继承所有版本约定）
        // 注意: 用 dependencies.project(String)(DependencyHandler.project) 而不是 project(String)(Project.project)。
        // 后者返回 Project 对象,Gradle 9 已弃用"用 Project 对象当依赖表示法",Gradle 10 会报错。
        val bom = dependencies.platform(dependencies.project(":unilibs-dependencies"))
        // 搜索 API 是纯 JDK 契约，不向消费方传递平台或第三方依赖。
        if (name == "unilibs-search-api") {
            dependencies.add("testImplementation", bom)
        } else {
            dependencies.add("implementation", bom)
            dependencies.add("annotationProcessor", bom)
            dependencies.add("compileOnly", bom)
        }

        // testFixtures 的配置不继承 implementation，上面的平台 BOM 不会流入
        // testFixturesCompileClasspath——fixtures 里 version-less 依赖（junit/assertj 及
        // unilibs-common 透传的 spring-*/jackson）会以空版本解析失败（Could not find g:a:.），
        // 故带 java-test-fixtures 的模块在此显式补齐同一平台。
        plugins.withId("java-test-fixtures") {
            dependencies.add("testFixturesImplementation", bom)
        }

        // 测试基线
        dependencies.add("testImplementation", "org.jetbrains.kotlin:kotlin-test-junit5")
        dependencies.add("testImplementation", "org.junit.jupiter:junit-jupiter")
        dependencies.add("testImplementation", "org.springframework.boot:spring-boot-starter-test")
        tasks.withType<Test>().configureEach { useJUnitPlatform() }
    }

    // ---- Kotlin 编译参数（仅对应用了 kotlin 的模块生效）----
    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(toolchainJavaVersion)
            compilerOptions {
                jvmTarget.set(JvmTarget.fromTarget(targetJavaVersion.toString()))
                jvmDefault.set(JvmDefaultMode.NO_COMPATIBILITY)
                freeCompilerArgs.addAll("-Xjsr305=strict", "-java-parameters")
            }
        }
    }

    // ---- Spring Boot starter 自动配置支持（仅 starter 模块需要）----
    // 只引入 spring-boot-autoconfigure 作为 compileOnly：starter 代码里用到的 @AutoConfiguration、
    // @ConditionalOnX 等注解都来自这个包。
    //
    // 不再注册 spring-boot-{autoconfigure,configuration}-processor：
    // - 这两个是 JSR-269 Java 注解处理器，在纯 Kotlin 模块里走 annotationProcessor 配置是空跑
    //   （只处理 .java，本项目无 Java 源码），还会触发 "Kotlin kapt compiler plugin is not configured" 警告。
    // - spring-boot-configuration-processor 目前没有 KSP 实现（见 spring-projects/spring-boot#28046），
    //   要真正生成 spring-configuration-metadata.json 必须引入 kapt；本项目走 KSP-first 路线，暂不引入 kapt。
    // - AutoConfiguration 的注册通过各模块手维护的
    //   src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports 完成，
    //   不依赖 autoconfigure-processor。
    plugins.withId("org.jetbrains.kotlin.plugin.spring") {
        dependencies.add("compileOnly", "org.springframework.boot:spring-boot-autoconfigure")
    }
}

// -----------------------------------------------------------------------------
// 调试任务：打印 Maven 本地仓库路径
// -----------------------------------------------------------------------------
// 用于排查：
// - 当前是否启用了 useMavenLocal
// - 当前 publishToMavenLocal 最终会发布到哪里
// - gradle.properties / 环境变量 / system property 哪个在生效
//
// 用法：
// ./gradlew printMavenRepoPath
tasks.register("printMavenRepoPath") {
    group = "help"
    description = "打印 Maven 本地仓库路径配置信息"

    doLast {
        val gradleProperty = providers.gradleProperty("maven.repo.local").orNull
        val envMavenUserHome = providers.environmentVariable("MAVEN_USER_HOME").orNull
        val systemProperty = System.getProperty("maven.repo.local")

        println("=".repeat(80))
        println("Maven 本地仓库路径配置信息：")
        println("=".repeat(80))
        println("1. 依赖解析是否启用 mavenLocal(): $useMavenLocal")
        println("2. gradle.properties 中的 maven.repo.local: ${gradleProperty ?: "未设置"}")
        println("3. 环境变量 MAVEN_USER_HOME: ${envMavenUserHome ?: "未设置"}")
        println("4. 系统属性 maven.repo.local: ${systemProperty ?: "未设置"}")
        println("5. 默认 Maven 本地仓库路径: $defaultMavenLocalRepo")
        println("-".repeat(80))
        println("✅ publishToMavenLocal 使用的路径: $effectiveMavenLocalRepo")
        println("提示: 可在 gradle.properties 中设置 maven.repo.local=/your/custom/path/.m2/repository")
        println("=".repeat(80))
    }
}

// -----------------------------------------------------------------------------
// 调试任务：打印 Java 配置
// -----------------------------------------------------------------------------
// 用于快速确认当前构建到底采用了哪套 Java 策略。
//
// 用法：
// ./gradlew printJavaConfig
tasks.register("printJavaConfig") {
    group = "help"
    description = "打印 Java 工具链和目标版本配置信息"

    doLast {
        println("=".repeat(80))
        println("Java 版本配置信息：")
        println("=".repeat(80))
        println("📦 项目版本: ${rootProject.version}")
        println("🔧 编译工具链版本 (Java Toolchain): $toolchainJavaVersion")
        println("🎯 目标字节码版本 (JVM Target): $targetJavaVersion")
        println("-".repeat(80))
        println("✅ 编译时使用: JDK $toolchainJavaVersion")
        println("✅ 运行时最低要求: JDK $targetJavaVersion")
        println("=".repeat(80))
        println()
        println("说明：")
        println("  • 编译工具链 (JDK $toolchainJavaVersion): 用于编译代码的 JDK 版本")
        println("  • 目标字节码 (JDK $targetJavaVersion): 生成的 class 文件兼容的 JDK 版本")
        println("  • 这样可以使用 Java $toolchainJavaVersion 的新特性编译, 但生成的库可以在 Java $targetJavaVersion+ 上运行")
        println("=".repeat(80))
    }
}

// -----------------------------------------------------------------------------
// 聚合发布任务
// -----------------------------------------------------------------------------
// 统一触发所有子模块的 publishToMavenLocal，方便一次性把整套产物发布到本地仓库。
//
// 用法：
// ./gradlew publishAllToMavenLocal
tasks.register("publishAllToMavenLocal") {
    group = "publishing"
    // 发布所有子项目（unilibs-* 库制品）+ 根工程的版本目录制品（unilibs-version-catalog）。
    // build-logic 不再发布。
    dependsOn((subprojects + rootProject).flatMap { it.tasks.withType<PublishToMavenLocal>().toList() })
}

// -----------------------------------------------------------------------------
// 家族自举发布（2026-10-07，iam 拆出配套）
// -----------------------------------------------------------------------------
// 可选便捷任务：把 iam 仓冷启动 build 所需的最小发布集（版本目录 + BOM + common +
// mybatis + redis）一次发布到家族本地仓。本仓自身不需要它——settings 的冷启动
// 源码直连已让 `./gradlew build` 零前置可跑；它服务的是 iam 仓独立工作流
// （无主仓同级目录时）与「把源码直连固化成发布件」的场景。
//
// 用法：
// ./gradlew bootstrapFamily
tasks.register("bootstrapFamily") {
    group = "publishing"
    description = "发布家族自举最小集（版本目录 + BOM + common + mybatis + redis），冷启动先跑一次"
    dependsOn("publishVersionCatalogPublicationToMavenLocal")
    dependsOn(":unilibs-dependencies:publishMavenPublicationToMavenLocal")
    dependsOn(":unilibs-common:publishMavenPublicationToMavenLocal")
    dependsOn(":unilibs-mybatis-spring-boot-starter:publishMavenPublicationToMavenLocal")
    dependsOn(":unilibs-redis-spring-boot-starter:publishMavenPublicationToMavenLocal")
}
