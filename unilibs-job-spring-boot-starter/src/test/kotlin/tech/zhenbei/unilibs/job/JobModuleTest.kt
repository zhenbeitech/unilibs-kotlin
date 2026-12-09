package tech.zhenbei.unilibs.job

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import tech.zhenbei.unilibs.job.config.AsyncAutoConfiguration
import tech.zhenbei.unilibs.job.config.QuartzAutoConfiguration
import tech.zhenbei.unilibs.job.core.SchedulerManager
import tech.zhenbei.unilibs.job.core.enums.JobDataKeyEnum
import tech.zhenbei.unilibs.job.core.handler.JobHandler
import tech.zhenbei.unilibs.job.core.service.JobLogFrameworkService
import java.time.LocalDateTime

/**
 * Job模块测试
 *
 * @author zhenbei.tech
 */
@SpringBootTest(
    classes = [
        QuartzAutoConfiguration::class,
        AsyncAutoConfiguration::class,
        JobModuleTest.TestConfiguration::class
    ]
)
@SpringJUnitConfig
class JobModuleTest {

    @Autowired
    private lateinit var schedulerManager: SchedulerManager

    @Test
    fun testSchedulerManagerBean() {
        assertNotNull(schedulerManager)
        println("SchedulerManager bean created successfully")
    }

    @Test
    fun testJobDataKeyEnum() {
        val jobDataKeys = JobDataKeyEnum.values()
        assertTrue(jobDataKeys.isNotEmpty())
        assertTrue(jobDataKeys.contains(JobDataKeyEnum.JOB_ID))
        assertTrue(jobDataKeys.contains(JobDataKeyEnum.JOB_HANDLER_NAME))
        assertTrue(jobDataKeys.contains(JobDataKeyEnum.JOB_HANDLER_PARAM))
        assertTrue(jobDataKeys.contains(JobDataKeyEnum.JOB_RETRY_COUNT))
        assertTrue(jobDataKeys.contains(JobDataKeyEnum.JOB_RETRY_INTERVAL))
        println("JobDataKeyEnum contains all required keys")
    }

    @Test
    fun testJobHandlerInterface() {
        val testJobHandler = object : JobHandler {
            override fun execute(param: String?): String? {
                return "Test execution result: $param"
            }
        }

        val result = testJobHandler.execute("test-param")
        assertNotNull(result)
        assertTrue(result!!.contains("test-param"))
        println("JobHandler interface works correctly: $result")
    }

    @Configuration
    class TestConfiguration {

        @Bean
        fun mockJobLogFrameworkService(): JobLogFrameworkService {
            return object : JobLogFrameworkService {
                override fun createJobLog(
                    jobId: Long,
                    beginTime: LocalDateTime,
                    jobHandlerName: String,
                    jobHandlerParam: String?,
                    executeIndex: Int
                ): Long {
                    println("Mock createJobLog called: jobId=$jobId, jobHandlerName=$jobHandlerName")
                    return 1L
                }

                override fun updateJobLogResultAsync(
                    logId: Long,
                    endTime: LocalDateTime,
                    duration: Int,
                    success: Boolean,
                    result: String?
                ) {
                    println("Mock updateJobLogResultAsync called: logId=$logId, success=$success")
                }
            }
        }
    }
}
