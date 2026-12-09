package tech.zhenbei.unilibs.job

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito
import org.mockito.Mockito.eq
import org.quartz.JobDataMap
import org.quartz.JobKey
import org.quartz.Scheduler
import tech.zhenbei.unilibs.job.core.SchedulerManager
import tech.zhenbei.unilibs.job.core.enums.JobDataKeyEnum

/**
 * Task 2（触发来源三键）SchedulerManager.triggerJob 重载测试（Scheduler 以 Mockito mock，
 * 直接断言传入的 JobDataMap 内容）：
 *
 * 1. 6 参重载把 TRIGGER_SOURCE/TRIGGERED_BY/REQUEST_UUID 三键 put 进 JobDataMap
 * 2. 旧 3 参签名保留：委托 6 参重载并传 ("scheduled", null, null)
 * 3. 旧 3 参路径 JobDataMap 原有内容（JOB_ID/JOB_HANDLER_NAME/JOB_HANDLER_PARAM）不变
 *
 * @author zhenbei.tech
 * @since 2026-10-14
 */
class SchedulerManagerTest {

    private val scheduler: Scheduler = Mockito.mock(Scheduler::class.java)
    private val schedulerManager = SchedulerManager(scheduler)

    // ------------------------------------------------------------------
    // ① 6 参重载：三键 put 进 JobDataMap
    // ------------------------------------------------------------------

    @Test
    fun sixArgTriggerJobCarriesTriggerSourceKeysInJobDataMap() {
        schedulerManager.triggerJob(77L, "sixArgJobHandler", "manual-param", "manual", "alice", "req-1")

        val dataCaptor: ArgumentCaptor<JobDataMap> = ArgumentCaptor.forClass(JobDataMap::class.java)
        Mockito.verify(scheduler).triggerJob(eq(JobKey("sixArgJobHandler")), dataCaptor.capture())

        val data = dataCaptor.value
        assertEquals(77L, data.getLong(JobDataKeyEnum.JOB_ID.name))
        assertEquals("sixArgJobHandler", data.getString(JobDataKeyEnum.JOB_HANDLER_NAME.name))
        assertEquals("manual-param", data.getString(JobDataKeyEnum.JOB_HANDLER_PARAM.name))
        assertEquals(
            "manual",
            data.getString(JobDataKeyEnum.TRIGGER_SOURCE.name),
            "TRIGGER_SOURCE 须原样 put 进 JobDataMap"
        )
        assertEquals("alice", data.getString(JobDataKeyEnum.TRIGGERED_BY.name), "TRIGGERED_BY 须原样 put 进 JobDataMap")
        assertEquals("req-1", data.getString(JobDataKeyEnum.REQUEST_UUID.name), "REQUEST_UUID 须原样 put 进 JobDataMap")
    }

    // ------------------------------------------------------------------
    // ② 旧 3 参签名保留：委托新重载并缺省 ("scheduled", null, null)，原有键内容不变
    // ------------------------------------------------------------------

    @Test
    fun legacyThreeArgTriggerJobDefaultsToScheduledSource() {
        schedulerManager.triggerJob(7L, "legacyJobHandler", null)

        val dataCaptor: ArgumentCaptor<JobDataMap> = ArgumentCaptor.forClass(JobDataMap::class.java)
        Mockito.verify(scheduler).triggerJob(eq(JobKey("legacyJobHandler")), dataCaptor.capture())

        val data = dataCaptor.value
        // 原有三键内容与改动前一致（定时调度路径行为不变）
        assertEquals(7L, data.getLong(JobDataKeyEnum.JOB_ID.name))
        assertEquals("legacyJobHandler", data.getString(JobDataKeyEnum.JOB_HANDLER_NAME.name))
        assertNull(data.getString(JobDataKeyEnum.JOB_HANDLER_PARAM.name))
        // 新增三键：scheduled 缺省 + null 触发人/请求标识
        assertEquals("scheduled", data.getString(JobDataKeyEnum.TRIGGER_SOURCE.name), "旧签名须缺省触发来源 scheduled")
        assertNull(data.getString(JobDataKeyEnum.TRIGGERED_BY.name))
        assertNull(data.getString(JobDataKeyEnum.REQUEST_UUID.name))
    }
}
