package tech.zhenbei.unilibs.ip.util

import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.common.util.lang.ObjectUtils
import tech.zhenbei.unilibs.ip.domain.Area
import tech.zhenbei.unilibs.ip.enums.AreaTypeEnum
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * 区域工具类
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
object AreaUtils {

    private val log = LoggerFactory.getLogger(AreaUtils::class.java)

    /**
     * Area 内存缓存，提升访问速度
     */
    private val areas: MutableMap<Int, Area> = mutableMapOf()

    init {
        val startTime = System.currentTimeMillis()

        areas[Area.ID_GLOBAL] = Area(
            id = Area.ID_GLOBAL,
            name = "全球",
            type = 0,
            parent = null,
            children = mutableListOf()
        )

        try {
            // 从 CSV 中加载数据
            val inputStream = AreaUtils::class.java.classLoader.getResourceAsStream("area.csv")
            inputStream?.use { stream ->
                BufferedReader(InputStreamReader(stream, "UTF-8")).use { reader ->
                    val lines = reader.readLines()

                    // 跳过标题行
                    val dataLines = lines.drop(1)

                    // 第一遍：创建所有区域对象
                    for (line in dataLines) {
                        val parts = line.split(",")
                        if (parts.size >= 4) {
                            val area = Area(
                                id = parts[0].toIntOrNull(),
                                name = parts[1].trim('"'), // 去除可能的引号
                                type = parts[2].toIntOrNull(),
                                parent = null,
                                children = mutableListOf()
                            )
                            area.id?.let { areas[it] = area }
                        }
                    }

                    // 第二遍：构建父子关系
                    for (line in dataLines) {
                        val parts = line.split(",")
                        if (parts.size >= 4) {
                            val areaId = parts[0].toIntOrNull()
                            val parentId = parts[3].toIntOrNull()

                            val area = areaId?.let { areas[it] }
                            val parent = parentId?.let { areas[it] }

                            if (area != null && parent != null && area != parent) {
                                area.parent = parent
                                parent.children.add(area)
                            }
                        }
                    }
                }
            }

            val endTime = System.currentTimeMillis()
            log.info("启动加载 AreaUtils 成功，耗时 ({}) 毫秒", endTime - startTime)

        } catch (e: Exception) {
            log.error("启动加载 AreaUtils 失败", e)
        }
    }

    /**
     * 获得指定编号对应的区域
     *
     * @param id 区域编号
     * @return 区域
     */
    fun getArea(id: Int?): Area? {
        return id?.let { areas[it] }
    }

    /**
     * 格式化区域
     *
     * @param id 区域编号
     * @return 格式化后的区域
     */
    fun format(id: Int?): String? {
        return format(id, " ")
    }

    /**
     * 格式化区域
     * 
     * 例如说：
     * 1. id = "静安区"时：上海 上海市 静安区
     * 2. id = "上海市"时：上海 上海市
     * 3. id = "上海"时：上海
     * 4. id = "美国"时：美国
     * 当区域在中国时，默认不显示中国
     *
     * @param id        区域编号
     * @param separator 分隔符
     * @return 格式化后的区域
     */
    fun format(id: Int?, separator: String): String? {
        // 获得区域
        var area = id?.let { areas[it] } ?: return null

        // 格式化
        val sb = StringBuilder()

        for (i in 0 until AreaTypeEnum.values().size) { // 避免死循环
            sb.insert(0, area.name ?: "")
            // "递归"父节点
            area = area.parent ?: break

            if (ObjectUtils.equalsAny(area.id, Area.ID_GLOBAL, Area.ID_CHINA)) { // 跳过父节点为中国的情况
                break
            }

            sb.insert(0, separator)
        }

        return sb.toString()
    }
}
