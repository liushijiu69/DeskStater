package com.liushijiu.manager

import com.liushijiu.task.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * 全局任务管理器（单例），基于协程提供单次任务与循环任务的统一调度与管理。
 *
 * 内部持有独立的 [CoroutineScope]（[Dispatchers.IO] + [SupervisorJob]），
 * 所有任务运行在 IO 线程池中，与 UI 线程完全隔离，不会阻塞 Compose 渲染。
 *
 * ## 任务类型
 *
 * 唯一入口 [submit] 接收 [Task] 接口实例，根据 [Task.getIntervalMs] 自动分流：
 * - **getIntervalMs() < 0** — 单次任务：执行一次 [Task.run] 后自动结束并执行 [Task.finally]
 * - **getIntervalMs() >= 0** — 循环任务：每隔指定毫秒重复执行 [Task.run]，
 *   每次执行前检查 [Task.cycleStop]，返回 true 时停止循环并执行 [Task.finally]
 *
 * ## 生命周期
 *
 * 每个任务对应一个独立协程，通过 [ConcurrentHashMap] 按 key 跟踪：
 * - 单次任务执行完毕后自动从 [singleJobs] 中移除
 * - 循环任务被取消或 [cycleStop] 终止后从 [cyclicTasks] 中移除
 * - 相同 key 重复 [submit] 会先取消旧任务（旧任务的 [Task.finally] 会被执行）
 * - 窗口关闭时应调用 [shutdown] 一次性清理全部任务
 *
 * ## 使用示例
 * ```kotlin
 * // SAM 方式（单次任务，默认 key 为空）
 * TaskManager.submit(Task { println("done") })
 *
 * // 工厂函数（自定义 key/interval）
 * TaskManager.submit(Task.simpleTask("heartbeat", 1000L) { sendHeartbeat() })
 *
 * // 完整实现
 * object MyTask : Task {
 *     override fun getKey() = "my-task"
 *     override fun getIntervalMs() = -1L
 *     override fun run() { /* 业务逻辑 */ }
 *     override fun finally() { /* 清理 */ }
 * }
 *
 * TaskManager.submit(MyTask)
 * TaskManager.cancel("my-task")
 * TaskManager.shutdown()
 * ```
 */
object TaskManager {

    /** 内部协程作用域，运行在 IO 线程池中，与 UI 线程完全隔离 */
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /** 单次任务 Job 跟踪容器，key → Job */
    private val singleJobs = ConcurrentHashMap<String, Job>()

    /** 循环任务内部信息 */
    private data class CyclicInfo(val task: Task, val job: Job)

    /** 循环任务容器，key → CyclicInfo */
    private val cyclicTasks = ConcurrentHashMap<String, CyclicInfo>()

    // ==================== 提交 ====================

    /**
     * 提交一个 [Task] 到任务管理器。
     *
     * 根据 [Task.getIntervalMs] 自动分流：
     * - **< 0** — 作为单次任务提交，执行一次 [Task.run] 后自动结束
     * - **>= 0** — 作为循环任务提交，按间隔重复执行直到被取消或 [Task.cycleStop] 返回 true
     *
     * 若相同 key 的任务已存在，旧任务会被取消并执行其 [Task.finally]。
     *
     * @param task 要提交的任务实例
     *
     * ## 示例
     * ```kotlin
     * // 单次任务
     * TaskManager.submit(Task { refreshUI() })
     *
     * // 循环任务
     * TaskManager.submit(Task.simpleTask("timer", 1000L) { tick() })
     * ```
     */
    fun submit(task: Task) {
        val key = task.getKey()
        singleJobs.remove(key)?.cancel()
        cyclicTasks.remove(key)?.job?.cancel()

        if (task.getIntervalMs() < 0) {
            submitSingle(task, key)
        } else {
            submitCyclic(task, key)
        }
    }

    /**
     * 提交单次任务到协程。
     *
     * 启动一个协程执行 [Task.run]，执行完毕后自动从 [singleJobs] 中移除并调用 [Task.finally]。
     *
     * @param task 任务实例
     * @param key  任务 key
     */
    private fun submitSingle(task: Task, key: String) {
        singleJobs[key] = scope.launch {
            try {
                task.run()
            } finally {
                singleJobs.remove(key)
                task.finally()
            }
        }
    }

    /**
     * 提交循环任务到协程。
     *
     * 启动一个协程，循环执行 [Task.run] 并在每次执行前检查 [Task.cycleStop]。
     * 循环终止或被取消时从 [cyclicTasks] 中移除并调用 [Task.finally]。
     *
     * @param task 任务实例
     * @param key  任务 key
     */
    private fun submitCyclic(task: Task, key: String) {
        val job = scope.launch {
            try {
                while (isActive && !task.cycleStop()) {
                    task.run()
                    delay(task.getIntervalMs())
                }
            } finally {
                cyclicTasks.remove(key)
                task.finally()
            }
        }
        cyclicTasks[key] = CyclicInfo(task, job)
    }

    // ==================== 管理 ====================

    /**
     * 取消指定 key 的任务。
     *
     * 同时查找单次任务和循环任务容器，找到后取消其协程。
     * 被取消的任务会执行其 [Task.finally]。
     *
     * @param key 要取消的任务标识
     * @return `true` 如果找到并成功取消了任务，`false` 如果不存在该 key 的任务
     */
    fun cancel(key: String): Boolean {
        val singleJob = singleJobs.remove(key)
        singleJob?.cancel()
        if (singleJob != null) return true
        val cyclicInfo = cyclicTasks.remove(key)
        cyclicInfo?.job?.cancel()
        return cyclicInfo != null
    }

    /**
     * 取消所有正在运行的任务。
     *
     * 遍历 [singleJobs] 和 [cyclicTasks]，取消所有协程并清空容器。
     * 每个被取消的任务都会执行其 [Task.finally]。
     */
    fun cancelAll() {
        singleJobs.values.forEach { it.cancel() }
        singleJobs.clear()
        cyclicTasks.values.forEach { it.job.cancel() }
        cyclicTasks.clear()
    }

    /**
     * 检查指定 key 的任务是否正在运行。
     *
     * 同时查询单次任务和循环任务容器。
     *
     * @param key 任务标识
     * @return `true` 如果任务存在且其协程处于活跃状态
     */
    fun isRunning(key: String): Boolean =
        singleJobs[key]?.isActive == true || cyclicTasks[key]?.job?.isActive == true

    /**
     * 关闭任务管理器。
     *
     * 执行以下操作：
     * 1. 取消所有正在运行的任务（每个任务的 [Task.finally] 会被调用）
     * 2. 清空任务容器
     * 3. 取消内部协程作用域，释放线程池资源
     *
     * 调用后 [TaskManager] 不再接受新任务，如需重新使用应重启应用。
     * 建议在窗口关闭事件中调用此方法。
     */
    fun shutdown() {
        cancelAll()
        scope.cancel()
    }
}
