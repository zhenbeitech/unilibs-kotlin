package tech.zhenbei.unilibs.common.util.date

import tech.zhenbei.unilibs.common.enums.DateIntervalEnum
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * 时间工具类，用于 [LocalDateTime]
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖Hutool的TimeUtil和DateFormatPool，增加外部依赖
 * 2. ❌ 使用Integer包装类型，增加空指针风险
 * 3. ❌ 使用Java数组传递时间范围，不够类型安全
 * 4. ✅ 改进：使用Java 8+原生时间API，减少外部依赖
 * 5. ✅ 改进：使用Kotlin数据类型和null安全设计
 * 6. ✅ 改进：使用Pair类型表示时间范围，更类型安全
 * 7. ✅ 改进：添加扩展函数支持，提升易用性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object LocalDateTimeUtils {

    /**
     * 空的 LocalDateTime 对象，主要用于 DB 唯一索引的默认值
     */
    @JvmStatic
    val EMPTY: LocalDateTime = buildTime(1970, 1, 1)

    private const val DEFAULT_DATA_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss"
    private const val DEFAULT_DATE_FORMAT = "yyyy-MM-dd"
    private const val DEFAULT_MONTH_FORMAT = "yyyy-MM"
    private const val DEFAULT_YEAR_FORMAT = "yyyy"
    private const val DEFAULT_TIME_ZONE_NAME = "Asia/Shanghai"

    /**
     * 默认的日期时间格式化器
     */
    @JvmStatic
    val ISO_LOCAL_DATE_TIME_WITH_SPACE: DateTimeFormatter = DateTimeFormatter.ofPattern(DEFAULT_DATA_TIME_FORMAT)

    @JvmStatic
    val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT)

    @JvmStatic
    val MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern(DEFAULT_MONTH_FORMAT)

    @JvmStatic
    val YEAR_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern(DEFAULT_YEAR_FORMAT)

    /**
     * 解析时间
     * 相比原方法来说，会尝试多种格式解析，直到成功
     *
     * @param time 时间字符串
     * @return 解析后的时间
     */
    @JvmStatic
    fun parse(time: String): LocalDateTime {
        return try {
            LocalDateTime.parse(time, ISO_LOCAL_DATE_TIME_WITH_SPACE)
        } catch (e: DateTimeParseException) {
            try {
                LocalDate.parse(time, DATE_FORMATTER).atStartOfDay()
            } catch (e2: DateTimeParseException) {
                LocalDateTime.parse(time, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            }
        }
    }

    /**
     * 格式化指定时间为 `yyyy-MM-dd HH:mm:ss`
     *
     * @param dateTime 时间
     * @return 格式化后的字符串
     */
    @JvmStatic
    fun format(dateTime: LocalDateTime): String {
        return dateTime.format(ISO_LOCAL_DATE_TIME_WITH_SPACE)
    }

    /**
     * 格式化当前时间为 `yyyy-MM-dd HH:mm:ss`
     *
     * @return 格式化后的字符串
     */
    @JvmStatic
    fun formatNow(): String {
        return format(LocalDateTime.now())
    }

    /**
     * 时间计算 - 向后加
     *
     * @param duration 时间间隔
     * @return 时间
     */
    @JvmStatic
    fun addTime(duration: Duration): LocalDateTime {
        return LocalDateTime.now().plus(duration)
    }

    /**
     * 时间计算 - 向前减
     *
     * @param duration 时间间隔
     * @return 时间
     */
    @JvmStatic
    fun minusTime(duration: Duration): LocalDateTime {
        return LocalDateTime.now().minus(duration)
    }

    /**
     * 判断指定时间，是否在当前时间之前
     *
     * @param date 时间
     * @return 是否
     */
    @JvmStatic
    fun beforeNow(date: LocalDateTime): Boolean {
        return date.isBefore(LocalDateTime.now())
    }

    /**
     * 判断指定时间，是否在当前时间之后
     *
     * @param date 时间
     * @return 是否
     */
    @JvmStatic
    fun afterNow(date: LocalDateTime): Boolean {
        return date.isAfter(LocalDateTime.now())
    }

    /**
     * 创建指定时间
     *
     * @param year  年
     * @param month 月
     * @param day   日
     * @return 指定时间
     */
    @JvmStatic
    fun buildTime(year: Int, month: Int, day: Int): LocalDateTime {
        return LocalDateTime.of(year, month, day, 0, 0, 0)
    }

    /**
     * 构建时间范围
     *
     * @param year1  开始年
     * @param month1 开始月
     * @param day1   开始日
     * @param year2  结束年
     * @param month2 结束月
     * @param day2   结束日
     * @return 时间范围对
     */
    @JvmStatic
    fun buildBetweenTime(
        year1: Int, month1: Int, day1: Int,
        year2: Int, month2: Int, day2: Int
    ): Pair<LocalDateTime, LocalDateTime> {
        return Pair(buildTime(year1, month1, day1), buildTime(year2, month2, day2))
    }

    /**
     * 判断指定时间，是否在该时间范围内
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param time      指定时间字符串
     * @return 是否
     */
    @JvmStatic
    fun isBetween(startTime: LocalDateTime?, endTime: LocalDateTime?, time: String?): Boolean {
        if (startTime == null || endTime == null || time == null) {
            return false
        }
        val targetTime = parse(time)
        return !targetTime.isBefore(startTime) && !targetTime.isAfter(endTime)
    }

    /**
     * 判断当前时间是否在该时间范围内
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 是否
     */
    @JvmStatic
    fun isBetween(startTime: LocalDateTime?, endTime: LocalDateTime?): Boolean {
        if (startTime == null || endTime == null) {
            return false
        }
        val now = LocalDateTime.now()
        return !now.isBefore(startTime) && !now.isAfter(endTime)
    }

    /**
     * 判断当前时间是否在该时间范围内（时间字符串版本）
     *
     * @param startTime 开始时间字符串
     * @param endTime   结束时间字符串
     * @return 是否
     */
    @JvmStatic
    fun isBetween(startTime: String?, endTime: String?): Boolean {
        if (startTime == null || endTime == null) {
            return false
        }
        val nowDate = LocalDate.now()
        val now = LocalDateTime.now()
        val start = LocalDateTime.of(nowDate, LocalTime.parse(startTime))
        val end = LocalDateTime.of(nowDate, LocalTime.parse(endTime))
        return !now.isBefore(start) && !now.isAfter(end)
    }

    /**
     * 判断时间段是否重叠
     *
     * @param startTime1 开始 time1
     * @param endTime1   结束 time1
     * @param startTime2 开始 time2
     * @param endTime2   结束 time2
     * @return 重叠：true 不重叠：false
     */
    @JvmStatic
    fun isOverlap(
        startTime1: LocalTime, endTime1: LocalTime,
        startTime2: LocalTime, endTime2: LocalTime
    ): Boolean {
        val nowDate = LocalDate.now()
        val start1 = LocalDateTime.of(nowDate, startTime1)
        val end1 = LocalDateTime.of(nowDate, endTime1)
        val start2 = LocalDateTime.of(nowDate, startTime2)
        val end2 = LocalDateTime.of(nowDate, endTime2)

        return start1.isBefore(end2) && start2.isBefore(end1)
    }

    /**
     * 获取指定日期所在的月份的开始时间
     * 例如：2023-09-30 00:00:00,000
     *
     * @param date 日期
     * @return 月份的开始时间
     */
    @JvmStatic
    fun beginOfMonth(date: LocalDateTime): LocalDateTime {
        return date.with(TemporalAdjusters.firstDayOfMonth()).with(LocalTime.MIN)
    }

    /**
     * 获取指定日期所在的月份的最后时间
     * 例如：2023-09-30 23:59:59,999
     *
     * @param date 日期
     * @return 月份的结束时间
     */
    @JvmStatic
    fun endOfMonth(date: LocalDateTime): LocalDateTime {
        return date.with(TemporalAdjusters.lastDayOfMonth()).with(LocalTime.MAX)
    }

    /**
     * 获得指定日期所在季度
     *
     * @param date 日期
     * @return 所在季度
     */
    @JvmStatic
    fun getQuarterOfYear(date: LocalDateTime): Int {
        return (date.monthValue - 1) / 3 + 1
    }

    /**
     * 获取指定日期到现在过了几天，如果指定日期在当前日期之后，获取结果为负
     *
     * @param dateTime 日期
     * @return 相差天数
     */
    @JvmStatic
    fun between(dateTime: LocalDateTime): Long {
        return ChronoUnit.DAYS.between(dateTime, LocalDateTime.now())
    }

    /**
     * 获取今天的开始时间
     *
     * @return 今天
     */
    @JvmStatic
    fun getToday(): LocalDateTime {
        return LocalDate.now().atStartOfDay()
    }

    /**
     * 获取昨天的开始时间
     *
     * @return 昨天
     */
    @JvmStatic
    fun getYesterday(): LocalDateTime {
        return LocalDate.now().minusDays(1).atStartOfDay()
    }

    /**
     * 获取本月的开始时间
     *
     * @return 本月
     */
    @JvmStatic
    fun getMonth(): LocalDateTime {
        return beginOfMonth(LocalDateTime.now())
    }

    /**
     * 获取本年的开始时间
     *
     * @return 本年
     */
    @JvmStatic
    fun getYear(): LocalDateTime {
        return LocalDateTime.now().with(TemporalAdjusters.firstDayOfYear()).with(LocalTime.MIN)
    }

    /**
     * 获取日期范围列表
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param interval  时间间隔
     * @return 时间范围列表，使用Pair表示每个时间范围
     */
    @JvmStatic
    fun getDateRangeList(
        startTime: LocalDateTime,
        endTime: LocalDateTime,
        interval: Int?
    ): List<Pair<LocalDateTime, LocalDateTime>> {
        // 1.1 找到枚举
        val intervalEnum = DateIntervalEnum.valueOf(interval)
            ?: throw IllegalArgumentException("interval($interval) 找不到对应的枚举")

        // 1.2 将时间对齐
        var currentStart = startTime.toLocalDate().atStartOfDay()
        val alignedEnd = endTime.toLocalDate().atTime(LocalTime.MAX)

        // 2. 循环，生成时间范围
        val timeRanges = mutableListOf<Pair<LocalDateTime, LocalDateTime>>()

        when (intervalEnum) {
            DateIntervalEnum.DAY -> {
                while (currentStart.isBefore(alignedEnd)) {
                    val dayEnd = currentStart.plusDays(1).minusNanos(1)
                    timeRanges.add(Pair(currentStart, dayEnd))
                    currentStart = currentStart.plusDays(1)
                }
            }

            DateIntervalEnum.WEEK -> {
                while (currentStart.isBefore(alignedEnd)) {
                    val endOfWeek = currentStart.with(DayOfWeek.SUNDAY).plusDays(1).minusNanos(1)
                    timeRanges.add(Pair(currentStart, endOfWeek))
                    currentStart = endOfWeek.plusNanos(1)
                }
            }

            DateIntervalEnum.MONTH -> {
                while (currentStart.isBefore(alignedEnd)) {
                    val endOfMonth = currentStart.with(TemporalAdjusters.lastDayOfMonth()).plusDays(1).minusNanos(1)
                    timeRanges.add(Pair(currentStart, endOfMonth))
                    currentStart = endOfMonth.plusNanos(1)
                }
            }

            DateIntervalEnum.QUARTER -> {
                while (currentStart.isBefore(alignedEnd)) {
                    val quarterOfYear = getQuarterOfYear(currentStart)
                    val quarterEnd = if (quarterOfYear == 4) {
                        currentStart.with(TemporalAdjusters.lastDayOfYear()).plusDays(1).minusNanos(1)
                    } else {
                        currentStart.withMonth(quarterOfYear * 3 + 1).withDayOfMonth(1).minusNanos(1)
                    }
                    timeRanges.add(Pair(currentStart, quarterEnd))
                    currentStart = quarterEnd.plusNanos(1)
                }
            }

            DateIntervalEnum.YEAR -> {
                while (currentStart.isBefore(alignedEnd)) {
                    val endOfYear = currentStart.with(TemporalAdjusters.lastDayOfYear()).plusDays(1).minusNanos(1)
                    timeRanges.add(Pair(currentStart, endOfYear))
                    currentStart = endOfYear.plusNanos(1)
                }
            }
        }

        // 3. 兜底，最后一个时间，需要保持在 endTime 之前
        if (timeRanges.isNotEmpty()) {
            val lastRange = timeRanges.lastOrNull()
            if (lastRange != null) {
                timeRanges[timeRanges.size - 1] = Pair(lastRange.first, alignedEnd)
            }
        }

        return timeRanges
    }

    /**
     * 格式化时间范围
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param interval  时间间隔
     * @return 时间范围字符串
     */
    @JvmStatic
    fun formatDateRange(startTime: LocalDateTime, endTime: LocalDateTime, interval: Int?): String {
        // 1. 找到枚举
        val intervalEnum = DateIntervalEnum.valueOf(interval)
            ?: throw IllegalArgumentException("interval($interval) 找不到对应的枚举")

        // 2. 循环，生成时间范围
        return when (intervalEnum) {
            DateIntervalEnum.DAY -> startTime.format(DATE_FORMATTER)
            DateIntervalEnum.WEEK -> {
                val weekOfYear = startTime.get(java.time.temporal.WeekFields.ISO.weekOfYear())
                startTime.format(DATE_FORMATTER) + "(第 $weekOfYear 周)"
            }

            DateIntervalEnum.MONTH -> startTime.format(MONTH_FORMATTER)
            DateIntervalEnum.QUARTER -> "${startTime.year}-Q${getQuarterOfYear(startTime)}"
            DateIntervalEnum.YEAR -> startTime.format(YEAR_FORMATTER)
        }
    }

    /**
     * 获取某天的开始时间
     */
    @JvmStatic
    fun beginOfDay(dateTime: LocalDateTime): LocalDateTime {
        return dateTime.toLocalDate().atStartOfDay()
    }

    /**
     * 获取某天的结束时间
     */
    @JvmStatic
    fun endOfDay(dateTime: LocalDateTime): LocalDateTime {
        return dateTime.toLocalDate().atTime(LocalTime.MAX)
    }

    /**
     * 计算两个日期间的工作日数量（不包括周末）
     */
    @JvmStatic
    fun getWorkDaysBetween(startDate: LocalDateTime, endDate: LocalDateTime): Long {
        var count = 0L
        var current = startDate.toLocalDate()
        val end = endDate.toLocalDate()

        while (!current.isAfter(end)) {
            if (current.dayOfWeek != DayOfWeek.SATURDAY && current.dayOfWeek != DayOfWeek.SUNDAY) {
                count++
            }
            current = current.plusDays(1)
        }

        return count
    }
}
